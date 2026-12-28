# 微信 AI 回复助手

两种版本都由你审核回复。项目独立开发，与微信官方无关。

## Android · 轻回 (Beta)

[下载 APK](https://github.com/azylah/WeChat-AI/releases/tag/android-v1.0.0-beta.1) · [手机端源码、使用方法与隐私说明](android/README.md)

Android 9 及以上，无需电脑。支持 OpenAI 和 DeepSeek，自备 API 密钥。默认手动粘贴，也可以按通知标题接收指定的微信消息，选择自动起草和悬浮预览。只有原通知提供可用的快捷回复操作时，才能核对对象并确认发送。否则请复制到微信手动发送。

自动起草会将匹配的通知正文提交给模型服务，可能产生费用。标题可能重名，请先用虚构消息测试。

## 桌面浏览器版

在本机浏览器里起草中文回复。粘贴几轮对话，写下自己的想法，选择表达风格和长度，再编辑模型给出的草稿。

**消息由你本人发送。** 桌面版不连接微信、不监听消息、不读取微信数据库，也不会自动发送。

### 快速开始

推荐使用 Windows 11 和 Python 3.11。需要一个可调用 OpenAI Responses API 的模型和自己的 API 密钥。调用可能产生费用。

1. 在仓库页面选择 **Code → Download ZIP**，解压后在包含 `app.py` 的目录打开 PowerShell。
2. 创建虚拟环境，安装依赖并创建本地配置。

```powershell
py -3 -m venv .venv
.\.venv\Scripts\python.exe -m pip install -r requirements.txt
if (-not (Test-Path .env)) { Copy-Item .env.example .env }
notepad .env
```

首次安装才需要创建配置。若已有 `.env`，请跳过复制步骤，以免覆盖原配置。

3. 在 `.env` 中填写 `OPENAI_API_KEY` 和 `OPENAI_MODEL`，保存后启动程序。以后只需在项目目录运行下面的命令。

```powershell
.\.venv\Scripts\python.exe -m streamlit run app.py --server.address 127.0.0.1
```

打开 [本机页面](http://127.0.0.1:8501)。修改配置后，在终端按 Ctrl+C 停止程序，再重新启动。

### 使用示例

| 输入项 | 示例 |
| --- | --- |
| 聊天记录 | 朋友：明天的展览还去吗？ |
| 真实想法 | 想去，下午两点有空，想约在北门。 |
| 表达风格与长度 | 自然随和 · 很短 |
| 可供审核的草稿 | 去呀，明天下午两点北门见，行吗？ |

生成后核对时间、地点和承诺，修改草稿，点击「复制回复」，再回到微信确认收件人并粘贴发送。若复制失败，可直接在编辑框中选中文字复制。

### 桌面版隐私

- 点击生成会将对话、补充想法和回复偏好发送给模型服务。只粘贴有权分享的必要片段，先移除姓名、联系方式、验证码等敏感信息。
- 请在自己的电脑上运行。复制功能会写入运行程序的电脑剪贴板，注意剪贴板历史和跨设备同步。
- 请勿公开 `.env`、真实聊天记录、含密钥的报错截图或日志。反馈问题时请使用虚构对话。

## 许可

Copyright © 2026 azylah。项目采用 [GNU General Public License v3.0](LICENSE)（`GPL-3.0-only`）。
