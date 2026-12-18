# 实验室化学品安全 MCP 服务（课程设计加分项）

这是一个本地运行的 **MCP Server**，通过 SSE transport 向后端暴露一个真实的外部工具：

| MCP 工具 | 作用 | 外部数据源 |
| --- | --- | --- |
| `query_chemical_safety` | 查询实验室化学品的分子式、分子量、IUPAC 名称、SMILES、InChIKey、GHS 信号词、危险性说明和防范说明 | [PubChem](https://pubchem.ncbi.nlm.nih.gov/)（NCBI 公开接口） |

## 启动

要求 Node.js 18+（本地环境为 Node 24）。

```powershell
cd E:\zuoyeyeye\houduan\mcp-lab-safety
npm install
npm start
```

或直接双击根目录的 `启动MCP实验室安全服务.bat`。启动后：

- SSE 地址：`http://127.0.0.1:3050/sse`
- 健康检查：`http://127.0.0.1:3050/health`

> 演示前必须保持这个 Node 进程运行；后端只在调用 MCP 工具时连接它。
> 数据库中的 MCP 服务“实验室化学品安全服务”已绑定到智能体“实验室设备助手”。

## 在 AI 工具箱中配置（换一台数据库重新初始化时）

1. 进入【AI 工具箱 → MCP 管理】修改或新增服务：
   - MCP 服务名称：`实验室化学品安全服务`
   - MCP URL：`http://127.0.0.1:3050/sse`
   - 传输方式：`SSE`（字典值 `sse`）
   - Auth Token：留空（本服务不校验）
2. 点击“拉取”，应拉出工具 `query_chemical_safety`，保存；
3. 进入【AI 工具箱 → 智能体管理】编辑“实验室设备助手”，在 MCP 工具中勾选 `query_chemical_safety`，保存；
4. 可以向智能体提问验证：
   > 实验室准备领用乙醇，帮我查一下它的安全信息。
   >
   > 丙酮有哪些 GHS 危险性？

预期：智能体显示调用 `query_chemical_safety`，工具返回 PubChem 的理化性质和 GHS 安全信息，智能体给出领用/存放/防护建议。

## 使用说明

- 支持英文名或 CAS 号，例如 `ethanol`、`64-17-5`；
- 支持常见中文名映射，例如乙醇、丙酮、甲醇、盐酸、硫酸、氢氧化钠等；
- 冷门化学品建议使用英文名或 CAS 号；
- 返回结果来自 PubChem 公共接口，具体操作仍需遵守学校危化品管理制度和现场 SDS；
- 原天气 MCP 服务与未绑定的 `weather-skill` 已移除，当前智能体只绑定两个实验室 Skill 和本化学品安全 MCP。

## 测试

```powershell
Invoke-WebRequest http://127.0.0.1:3050/health
```

也可以让智能体查询“乙醇的安全信息”或“丙酮的GHS危害”验证 MCP 调用。
