# from openai import OpenAI
# import httpx

# # SSL bypass for corporate network (temporary)
# client = OpenAI(
#     http_client=httpx.Client(verify=False)
# )

# def generate_documentation(code: str, language: str):
#     try:
#         response = client.responses.create(
#             model="gpt-4o-mini",
#             input=f"Explain this {language} code:\n{code}"
#         )

#         return {
#             "result": response.output[0].content[0].text
#         }

#     except Exception as e:
#         return {"error": str(e)}
def generate_documentation(code: str, language: str):
    return {
        "result": f"This is a sample documentation for {language} code."
    }