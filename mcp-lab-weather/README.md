# 实验室天气 MCP 服务（课程设计加分项）

这是一个本地运行的 **MCP Server**，通过 SSE transport 向后端暴露一个真实的外部工具：

| MCP 工具 | 作用 | 外部数据源 |
| --- | --- | --- |
| `query_city_weather` | 查询指定城市当前天气（气温、湿度、风速、天气状况、观测时间） | [Open-Meteo](https://open-meteo.com/) 免费公开接口 |

## 启动

要求 Node.js 18+（本地环境为 Node 24）。

```powershell
cd E:\zuoyeyeye\houduan\mcp-lab-weather
npm install
npm start
```

或直接双击根目录的 `启动MCP天气服务.bat`。启动后：

- SSE 地址：`http://127.0.0.1:3050/sse`
- 健康检查：`http://127.0.0.1:3050/health`

> 演示前必须保持这个 Node 进程运行；后端只在调用 MCP 工具时连接它。
> 本机数据库已经配置了 MCP 服务“实验室天气服务”，并把工具绑定到智能体“实验室设备助手”。

## 在 AI 工具箱中配置（换一台数据库重新初始化时）

1. 进入【AI 工具箱 → MCP 管理】新增：
   - MCP 服务名称：`实验室天气服务`
   - MCP URL：`http://127.0.0.1:3050/sse`
   - 传输方式：`SSE`（字典值 `sse`）
   - Auth Token：留空（本服务不校验）
2. 点击“拉取”，应拉出工具 `query_city_weather`，保存；
3. 进入【AI 工具箱 → 智能体管理】编辑“实验室设备助手”，在 MCP 工具中勾选 `query_city_weather`，保存；
4. 可以向智能体提问验证：
   > 实验室明天要搬运设备到实验楼，帮我查一下北京现在的天气。

预期：智能体显示调用 `query_city_weather`，工具返回真实天气数据，智能体据此给出搬运设备的防潮、防滑等提示。

## 备注

- 天气数据需要访问外网 Open-Meteo；若网络不可达，工具会返回“查询天气失败”，不会编造天气数据。
- 本项目已同时保留实验室知识库、Skill、`lab_tool` 和 MCP 工具；这样能演示“本地业务工具 + 外部 MCP 工具”的混合调用。
