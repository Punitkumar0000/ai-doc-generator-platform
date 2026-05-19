import os

from dotenv import load_dotenv
from openai import APIConnectionError, APITimeoutError, OpenAI


load_dotenv()


def generate_documentation(code: str, language: str):
    api_key = os.getenv("OPENAI_API_KEY")
    model = os.getenv("OPENAI_MODEL", "gpt-4o-mini")

    if not api_key:
        return {
            "error": "OPENAI_API_KEY is not configured. Add it to ai-service/.env or your shell environment."
        }

    try:
        client = OpenAI(api_key=api_key, timeout=30.0, max_retries=0)
        response = client.responses.create(
            model=model,
            input=[
                {
                    "role": "system",
                    "content": (
                        "You generate clear, practical developer documentation. "
                        "Explain purpose, inputs, outputs, important behavior, edge cases, "
                        "and include concise usage notes when helpful."
                    ),
                },
                {
                    "role": "user",
                    "content": f"Document this {language} code:\n\n```{language}\n{code}\n```",
                },
            ],
        )

        return {
            "result": response.output_text,
            "model": model,
        }

    except APITimeoutError:
        return {
            "error": "OpenAI request timed out. Check your internet connection, proxy, firewall, or OPENAI_API_KEY."
        }
    except APIConnectionError:
        return {
            "error": "Could not connect to OpenAI. Check your internet connection, proxy, firewall, or OPENAI_API_KEY."
        }
    except Exception as e:
        return {"error": str(e)}
