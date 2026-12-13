from fastapi import FastAPI, Request
from fastapi.staticfiles import StaticFiles
from fastapi.templating import Jinja2Templates
import httpx
import dotenv
import os
import random
import time
from contextlib import asynccontextmanager
import asyncio
import json
import pydantic
import pathcheck

sessions={}

class Answer(pydantic.BaseModel):
    answer: str

async def cleanup_task():
    while True:
        await asyncio.sleep(600)  # 每 10 分鐘掃一次
        now = time.time()
        expired = [k for k, v in sessions.items() if now - v["created_at"] > 3600]
        for k in expired:
            del sessions[k]

@asynccontextmanager
async def lifespan(app: FastAPI):
    asyncio.create_task(cleanup_task())
    yield

app = FastAPI(lifespan=lifespan)
dotenv.load_dotenv()
templates = Jinja2Templates(directory="templates")

@app.get("/game/{session_id}")
async def game(request: Request, session_id: str):
    return templates.TemplateResponse(
        request=request,
        name="game.html",
        context={"session_id": session_id}
    )

@app.get("/question/topic/{topic}/level/{level}")
async def getQuestion(topic: str, level: int, apiKey: str=""):
    if apiKey == "":
        apiKey = os.getenv("CODELINGO_SECRET")
    async with httpx.AsyncClient() as client:
        response = await client.get(f"http://localhost:3005/api/generateQuestion/language/monkey",
        params={"topic": topic, "level": level, "apiKey": apiKey})
        ret=response.json()
        session_id = f"{random.randint(0, 9999):04d}"
        ret['session_id']=session_id
        ret['created_at']=time.time()
        sessions[session_id]=ret
        return ret

@app.get("/question/session_id/{session_id}")
async def getQuestionForSession(session_id: str):
    if session_id in sessions:
        return sessions[session_id]
    return None

@app.get("/isSessionIdValid/session_id/{session_id}")
async def isSessionIdValid(session_id: str):
    if session_id in sessions:
        return True
    if session_id=="1234": # for testing
        return True
    return False

@app.get("/answer/{session_id}")
async def getLastAnwserState(session_id: str):
    if session_id in sessions:
        if "lastAnswerState" in sessions[session_id]:
            return sessions[session_id]["lastAnswerState"]
    return {"error": True, "reason": "session not found"}

@app.post("/answer/{session_id}")
async def answer(session_id: str, request: Answer):
    if session_id in sessions:
        answer=request.answer
        question = sessions[session_id]
        # check whether the answer is correct
        additional=json.loads(question["additional"])
        start=additional['items']['players']['monkey']
        target=additional['items']['destination']
        obstacles=[]
        if additional['items']['entities'] and additional['items']['entities']['obstacle_shadow']:
            obstacles=additional['items']['entities']['obstacle_shadow']
        answers=answer.split(",")
        print(answer)
        path_history=pathcheck.check_path_success(start, target, obstacles, answers, debug=False)
        correct=path_history['correct']
        # options=question["options"][0]
        lastAnswerState={"error": True, "reason": "error", "path": path_history["path"]}
        if correct:
            lastAnswerState={"answer": answer, "error": False, "path": path_history["path"]}
        question["lastAnswerState"]=lastAnswerState
        return lastAnswerState
    else:
        return {"error": True, "reason": "session not found"}

app.mount("/", StaticFiles(directory="static", html=True), name="static")
