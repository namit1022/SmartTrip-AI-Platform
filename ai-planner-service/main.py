import os
import json
import google.generativeai as genai
import googlemaps
import redis
from fastapi import FastAPI, HTTPException
from pydantic import BaseModel
from dotenv import load_dotenv

# --- SETUP AND CONFIGURATION ---

load_dotenv()
app = FastAPI()

# --- Configure API clients ---
# !! CHANGED FROM OPENAI TO GOOGLE GEMINI !!
try:
    genai.configure(api_key=os.getenv("GEMINI_API_KEY"))
    gemini_model = genai.GenerativeModel('gemini-flash-lite-latest')
    print("Successfully configured Google Gemini.")
except Exception as e:
    print(f"Error initializing Google Gemini: {e}")
    gemini_model = None

try:
    gmaps_client = googlemaps.Client(key=os.getenv("GOOGLE_MAPS_API_KEY"))
    print("Successfully configured Google Maps.")
except Exception as e:
    print(f"Error initializing Google Maps client: {e}")
    gmaps_client = None

# --- Configure Redis client ---
try:
    redis_client = redis.Redis(host='localhost', port=6379, db=0, decode_responses=True)
    redis_client.ping()
    print("Successfully connected to Redis.")
except redis.exceptions.ConnectionError as e:
    print(f"Could not connect to Redis: {e}")
    redis_client = None

# --- DATA MODELS ---

class ItineraryRequest(BaseModel):
    destination: str
    duration_days: int
    interests: list[str]

# --- HELPER FUNCTIONS ---

def get_places_for_city(city_name: str, interests: list[str]):
    """Uses the Google Places API to find relevant attractions."""
    if not gmaps_client:
        return "Could not connect to Google Maps API."

    interest_query = " ".join(interests)
    query = f"top tourist attractions in {city_name} for {interest_query}"

    try:
        places_result = gmaps_client.places(query=query)
        if not places_result or 'results' not in places_result:
            return "No places found."

        formatted_places = []
        for i, place in enumerate(places_result['results'][:5]):
            place_name = place.get('name', 'N/A')
            rating = place.get('rating', 'N/A')
            formatted_places.append(f"{i+1}. {place_name} (Rating: {rating})")

        return "\n".join(formatted_places)
    except Exception as e:
        print(f"Google Maps API error: {e}")
        return "Error fetching places from Google Maps."

# --- API ENDPOINT ---

@app.post("/api/ai/generate-itinerary")
def generate_itinerary(request: ItineraryRequest):
    """Generates an itinerary using Google Gemini and caches the result."""
    if not all([redis_client, gemini_model, gmaps_client]):
        raise HTTPException(status_code=500, detail="A required service is not available.")

    # --- Caching Logic ---
    cache_key = f"itinerary:gemini:v1:{request.destination}:{request.duration_days}:{','.join(sorted(request.interests))}"
    cached_result = redis_client.get(cache_key)
    if cached_result:
        print("Returning response from CACHE")
        return json.loads(cached_result)

    print("CACHE MISS: Generating new itinerary from scratch.")

    # --- Step 1: Gather Data ---
    print(f"Fetching places for {request.destination}...")
    attractions = get_places_for_city(request.destination, request.interests)
    print(f"Found attractions:\n{attractions}")

    # --- Step 2: Construct the Prompt (slightly modified for Gemini) ---
    prompt = f"""
    You are an expert travel agent. Your task is to create a detailed, day-by-day travel itinerary.

    **Travel Details:**
    - Destination: {request.destination}
    - Duration: {request.duration_days} days
    - Traveler's Interests: {', '.join(request.interests)}

    **Available Attractions:**
    Here is a list of top attractions at the destination:
    {attractions}

    **Instructions:**
    1. Create a logical and exciting itinerary for the specified number of days.
    2. Group attractions that are geographically close to each other on the same day.
    3. For each day, provide a morning, afternoon, and evening plan.
    4. Include at least one local food suggestion for each day.
    5. Your final output must be a valid JSON object only. Do not include the ```json markdown wrapper.
    6. The JSON object must follow this exact structure:
       {{
         "destination": "{request.destination}",
         "duration_days": {request.duration_days},
         "itinerary": {{
           "Day 1": {{
             "morning": "Activity or place name",
             "afternoon": "Activity or place name",
             "evening": "Activity or place name",
             "food_suggestion": "Dish or restaurant name"
           }},
           "Day 2": {{...}}
         }}
       }}
    """

    # --- Step 3: Call the Gemini Model ---
    print("Sending prompt to Google Gemini...")
    try:
        # !! API CALL IS DIFFERENT FOR GEMINI !!
        response = gemini_model.generate_content(prompt)

        # Gemini's response needs to be cleaned up a bit
        response_text = response.text
        clean_json_text = response_text.strip().replace("```json", "").replace("```", "")

        print("Received response from Google Gemini.")

        # --- Step 4: Parse, Cache, and Return ---
        itinerary_json = json.loads(clean_json_text)

        redis_client.set(cache_key, json.dumps(itinerary_json), ex=3600)

        return itinerary_json

    except Exception as e:
        print(f"An error occurred with the Google Gemini API call: {e}")
        raise HTTPException(status_code=500, detail="Failed to generate itinerary from AI model.")