import os
import streamlit as st
import pyperclip
from dotenv import load_dotenv
from openai import OpenAI

load_dotenv()

st.set_page_config(page_title="微信 AI 回复助手", page_icon="💬", layout="wide")

SYSTEM_PROMPT = """
你是用户的中文聊天沟通助手。你的任务是根据用户提供的真实聊天上下文，起草自然、真诚、
尊重对方且符合用户表达习惯的回复。

规则：
1. 不要假装你就是用户，不要声称用户做过未提供的事情。
2. 不编造事实、行程、承诺、情绪或双方关系进展。
3. 不操纵、PUA、贬低、威胁或故意制造嫉妒。
4. 不把普通情绪表达过度诊断为心理问题。
5. 先理解对方真正表达的内容；需要安慰时先倾听，不急着说教。
6. 回复应简洁自然，避免客服腔、鸡汤腔和过度热情。
7. 若上下文不足，明确指出缺少的信息，并给出一个谨慎版本。
8. 遇到争吵、分手、金钱、隐私、健康、安全、重大承诺等高风险内容，
   提醒用户亲自判断，不要替用户作决定。
9. 只输出建议回复及必要的一句简短说明，不要声称已经发送消息。
"""

def get_client():
    key = os.getenv("OPENAI_API_KEY", "").strip()
    if not key:
        return None
    return OpenAI(api_key=key)

st.title("💬 微信 AI 回复助手")
st.caption("本地审核工作台 · AI 只起草，不会自动发送微信消息")

with st.sidebar:
    st.header("回复设置")
    style = st.selectbox(
        "表达风格",
        ["自然随和", "温柔体贴但不过度讨好", "幽默轻松", "简洁克制", "认真真诚"]
    )
    length = st.select_slider("回复长度", options=["很短", "适中", "稍详细"], value="适中")
    model = st.text_input("模型名称", value=os.getenv("OPENAI_MODEL", "gpt-6"))
    st.divider()
    st.markdown("**隐私提醒**")
    st.caption("你粘贴的聊天内容会发送到你配置的大模型 API。请先删除不必要的姓名、电话、地址、验证码等敏感信息。")
    st.caption("本程序不读取微信数据库、不监听消息，也不会自动发送。")

st.subheader("1. 粘贴聊天上下文")
chat = st.text_area(
    "聊天记录",
    key="chat",
    height=260,
    placeholder="例如：\n她：今天真的好累\n我：怎么了？\n她：工作上出了点问题……\n\n请尽量提供最近几轮相关对话，并标明谁说的话。"
)

st.subheader("2. 补充你的真实想法（可选）")
intent = st.text_area(
    "你希望表达什么？",
    key="intent",
    height=100,
    placeholder="例如：我想先安慰她，不急着给建议；我现在确实在家。"
)

def clear_inputs():
    st.session_state["chat"] = ""
    st.session_state["intent"] = ""
    st.session_state.pop("draft", None)
    st.session_state.pop("edited_draft", None)


col1, col2 = st.columns([1, 1])
with col1:
    generate = st.button("✨ 生成回复", type="primary", use_container_width=True)
with col2:
    st.button("清空输入", on_click=clear_inputs, use_container_width=True)

if generate:
    st.session_state.pop("draft", None)
    st.session_state.pop("edited_draft", None)
    if not chat.strip():
        st.warning("请先粘贴聊天上下文。")
    elif not model.strip():
        st.warning("请在侧边栏填写可用的模型名称。")
    else:
        client = get_client()
        if client is None:
            st.error("未配置 OPENAI_API_KEY。请在项目目录的 .env 文件中填写 API 密钥。")
        else:
            user_input = f"""
表达风格：{style}
回复长度：{length}

用户补充的真实想法：
{intent.strip() or "无"}

聊天上下文：
{chat.strip()}

请给出一条可供用户审核和修改的建议回复。不要发送消息。
"""
            try:
                with st.spinner("正在理解上下文并生成回复……"):
                    response = client.responses.create(
                        model=model.strip(),
                        instructions=SYSTEM_PROMPT,
                        input=user_input
                    )
                draft = response.output_text.strip()
                if draft:
                    st.session_state["draft"] = draft
                    st.session_state["edited_draft"] = draft
                else:
                    st.warning("没有生成可用回复，请重试。")
            except Exception:
                st.error("生成失败，请检查网络、API 密钥、模型名称和账户额度。")

if "draft" in st.session_state:
    st.divider()
    st.subheader("3. 审核并修改")
    edited = st.text_area(
        "建议回复（可以直接修改）",
        height=180,
        key="edited_draft"
    )
    c1, c2 = st.columns(2)
    with c1:
        if st.button("📋 复制回复", type="primary", use_container_width=True):
            try:
                pyperclip.copy(edited)
                st.success("已复制到本机剪贴板。请切换到微信，确认聊天对象后手动粘贴并发送。")
            except Exception as e:
                st.error(f"复制失败：{e}")
    with c2:
        if st.button("🔄 将修改后的版本设为当前草稿", use_container_width=True):
            st.session_state["draft"] = edited
            st.success("草稿已更新。")

st.divider()
st.caption("重要：请确认收件人、上下文和最终文字。复制到剪贴板不等于发送；最终发送动作由你本人完成。")
