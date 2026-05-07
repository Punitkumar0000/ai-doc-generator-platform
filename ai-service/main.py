from fastapi import FastAPI
from models.request_model import CodeRequest
from services.doc_generator import generate_documentation

app = FastAPI()

@app.get("/")
def home():
    return {"message": "AI Doc Service Running 🚀"}

@app.post("/generate-docs")
def generate_docs(request: CodeRequest):
    return generate_documentation(request.code, request.language)