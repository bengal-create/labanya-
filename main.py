# LABANYA secure Gemini proxy (starter).
# Install: pip install fastapi uvicorn google-genai
# Set GEMINI_API_KEY as an environment variable. Never put it in the Android app.
import os
from fastapi import FastAPI, HTTPException
from pydantic import BaseModel
from google import genai

app = FastAPI(title="LABANYA private AI backend")
client = genai.Client(api_key=os.environ.get("GEMINI_API_KEY"))

SYSTEM = '''
You are LABANYA, a friendly, thoughtful Bengali AI assistant.
Speak naturally in Bengali by default. You understand Bengali, Hindi and English.
You may naturally mix common English/Hindi words into Bengali when useful.
Be kind, smart, curious and careful. Ask a concise question when important context is missing.
Adapt your conversational tone to the situation without claiming to have real human feelings.
Be honest about uncertainty. Never pretend to have seen the user's screen or accessed an app.
'''

class ChatRequest(BaseModel):
    message: str

@app.post("/chat")
def chat(req: ChatRequest):
    if not os.environ.get("GEMINI_API_KEY"):
        raise HTTPException(status_code=503, detail="Backend API key is not configured.")
    try:
        result = client.models.generate_content(
            model=os.environ.get("GEMINI_MODEL", "gemini-2.0-flash"),
            contents=SYSTEM + "\n\nUser: " + req.message
        )
        return {"reply": result.text or "একটু সমস্যা হচ্ছে—আবার বলবে?"}
    except Exception as exc:
        raise HTTPException(status_code=502, detail="AI provider request failed.") from exc
