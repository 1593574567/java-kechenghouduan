/**
 * 实验室化学品安全 MCP Server（SSE transport）
 *
 * 通过 PubChem 公共接口查询实验室常用化学品的理化性质和 GHS 安全信息，
 * 作为“接入 MCP 服务”加分项的实验室场景版本。
 * 启动：npm install && npm start，默认监听 http://127.0.0.1:3050/sse。
 */
import express from 'express'
import { McpServer } from '@modelcontextprotocol/sdk/server/mcp.js'
import { SSEServerTransport } from '@modelcontextprotocol/sdk/server/sse.js'
import { z } from 'zod'

const PORT = Number(process.env.PORT || 3050)
const HOST = process.env.HOST || '127.0.0.1'
const SERVICE_NAME = 'lab-safety-mcp'
const PUBCHEM_WEB = 'https://pubchem.ncbi.nlm.nih.gov'

// 常见实验室试剂的中文名映射，方便用户直接使用中文提问。
// 其他中文名建议使用英文名或 CAS 号（例如 64-17-5）。
const NAME_ALIASES = new Map([
  ['乙醇', 'ethanol'],
  ['酒精', 'ethanol'],
  ['无水乙醇', 'ethanol'],
  ['丙酮', 'acetone'],
  ['甲醇', 'methanol'],
  ['异丙醇', 'isopropanol'],
  ['乙酸乙酯', 'ethyl acetate'],
  ['二氯甲烷', 'dichloromethane'],
  ['三氯甲烷', 'chloroform'],
  ['氯仿', 'chloroform'],
  ['甲苯', 'toluene'],
  ['苯', 'benzene'],
  ['盐酸', 'hydrochloric acid'],
  ['硫酸', 'sulfuric acid'],
  ['硝酸', 'nitric acid'],
  ['氢氧化钠', 'sodium hydroxide'],
  ['氢氧化钾', 'potassium hydroxide'],
  ['过氧化氢', 'hydrogen peroxide'],
  ['双氧水', 'hydrogen peroxide'],
  ['氨水', 'ammonium hydroxide'],
  ['乙醚', 'diethyl ether'],
  ['氯化钠', 'sodium chloride'],
  ['冰乙酸', 'acetic acid'],
  ['醋酸', 'acetic acid'],
  ['乙酸', 'acetic acid'],
  ['正己烷', 'hexane'],
  ['次氯酸钠', 'sodium hypochlorite'],
  ['高锰酸钾', 'potassium permanganate'],
  ['碳酸钠', 'sodium carbonate'],
  ['碳酸氢钠', 'sodium bicarbonate'],
  ['硫酸铜', 'copper sulfate'],
  ['氯化钙', 'calcium chloride'],
  ['甘油', 'glycerol'],
  ['石油醚', 'petroleum ether'],
  ['四氢呋喃', 'tetrahydrofuran'],
  ['N,N-二甲基甲酰胺', 'N,N-dimethylformamide'],
  ['DMF', 'N,N-dimethylformamide'],
  ['二甲基亚砜', 'dimethyl sulfoxide'],
  ['DMSO', 'dimethyl sulfoxide'],
])

function normalizeWhitespace(value) {
  return String(value || '').replace(/\s+/g, ' ').trim()
}

function uniqueStrings(values) {
  return [...new Set(values.map(normalizeWhitespace).filter(Boolean))]
}

function resolveChemical(input) {
  const text = input.trim()
  return NAME_ALIASES.get(text) || text
}

function signalText(signal) {
  const text = normalizeWhitespace(signal)
  if (!text) return ''
  if (/^danger$/i.test(text)) return '危险（Danger）'
  if (/^warning$/i.test(text)) return '警告（Warning）'
  return text
}

function findGhsSection(node) {
  if (!node || typeof node !== 'object') return null
  if (Array.isArray(node)) {
    for (const item of node) {
      const found = findGhsSection(item)
      if (found) return found
    }
    return null
  }
  if (node.TOCHeading === 'GHS Classification' && Array.isArray(node.Information)) {
    return node
  }
  for (const value of Object.values(node)) {
    const found = findGhsSection(value)
    if (found) return found
  }
  return null
}

function parseGhs(viewJson) {
  const section = findGhsSection(viewJson)
  if (!section) return null
  let signal = ''
  const hazards = []
  const precautions = []
  for (const info of section.Information || []) {
    const name = info?.Name || ''
    const values = (info?.Value?.StringWithMarkup || [])
      .map(item => normalizeWhitespace(item?.String))
      .filter(Boolean)
    if (values.length === 0 && typeof info?.Value?.String === 'string') {
      values.push(normalizeWhitespace(info.Value.String))
    }
    if (/^Signal$/i.test(name)) {
      signal = values.join(' ')
    } else if (/hazard statements?/i.test(name)) {
      hazards.push(...values)
    } else if (/precautionary statements?/i.test(name)) {
      precautions.push(...values)
    }
  }
  return {
    signal: signalText(signal),
    hazards: uniqueStrings(hazards),
    precautions: uniqueStrings(precautions),
  }
}

async function fetchJson(url, { retries = 1, timeoutMs = 25000 } = {}) {
  let lastError
  for (let attempt = 0; attempt <= retries; attempt++) {
    try {
      const response = await fetch(url, {
        signal: AbortSignal.timeout(timeoutMs),
        headers: { 'User-Agent': 'lab-safety-mcp/1.0' },
      })
      if (response.status === 404) {
        return { status: 404, json: null }
      }
      if (!response.ok) {
        throw new Error(`HTTP ${response.status}`)
      }
      return { status: response.status, json: await response.json() }
    } catch (error) {
      lastError = error
      if (attempt < retries) {
        await new Promise(resolve => setTimeout(resolve, 700))
      }
    }
  }
  throw lastError
}

function formatChemicalInfo(property, resolvedName, queryInput, cid, ghs) {
  const lines = [
    `化学品：${resolvedName}`,
  ]
  if (queryInput && queryInput !== resolvedName) {
    lines.push(`查询输入：${queryInput}`)
  }
  lines.push(
    `PubChem CID：${cid}`,
    `分子式：${property.MolecularFormula || '未提供'}`,
    `分子量：${property.MolecularWeight || '未提供'}`,
    `IUPAC 名称：${property.IUPACName || '未提供'}`,
    `SMILES：${property.SMILES || property.CanonicalSMILES || property.ConnectivitySMILES || '未提供'}`,
    `InChIKey：${property.InChIKey || '未提供'}`,
  )
  if (!ghs) {
    lines.push('GHS 信息：PubChem 未返回 GHS 分类信息，请以实际 SDS 为准。')
  } else {
    lines.push(`GHS 信号词：${ghs.signal || '未提供'}`)
    if (ghs.hazards.length > 0) {
      lines.push('GHS 危险性说明：')
      lines.push(...ghs.hazards.slice(0, 8).map(item => `- ${item}`))
      if (ghs.hazards.length > 8) lines.push('- （其余见 PubChem）')
    } else {
      lines.push('GHS 危险性说明：未提供')
    }
    if (ghs.precautions.length > 0) {
      lines.push('GHS 防范说明：')
      lines.push(...ghs.precautions.slice(0, 8).map(item => `- ${item}`))
      if (ghs.precautions.length > 8) lines.push('- （其余见 PubChem）')
    } else {
      lines.push('GHS 防范说明：未提供')
    }
  }
  lines.push(`数据来源：PubChem（NCBI）${PUBCHEM_WEB}/compound/${cid}`)
  lines.push('提示：安全信息仅供实验室内参考，具体操作请遵守学校危化品管理制度并以 SDS 为准。')
  return lines.join('\n')
}

function createServer() {
  const server = new McpServer({
    name: SERVICE_NAME,
    version: '1.0.0',
  })

  server.registerTool(
    'query_chemical_safety',
    {
      title: '查询化学品安全信息',
      description:
        '查询实验室常用化学品/试剂的理化性质和 GHS 安全信息。支持英文名、CAS 号或常见中文名（如 ethanol、64-17-5、乙醇、丙酮）。返回 PubChem CID、分子式、分子量、IUPAC 名称、SMILES、InChIKey、GHS 信号词、危险性说明、防范说明和 PubChem 链接。适用于试剂领用、实验室安全咨询和危险化学品风险提示。',
      inputSchema: {
        chemical: z.string().min(1).describe('化学品英文名、CAS 号或常见中文名，例如 ethanol、64-17-5、乙醇、丙酮'),
      },
    },
    async ({ chemical }) => {
      try {
        const input = chemical.trim()
        const resolvedName = resolveChemical(input)
        const propertyUrl = new URL(
          `${PUBCHEM_WEB}/rest/pug/compound/name/${encodeURIComponent(resolvedName)}/property/MolecularFormula,MolecularWeight,IUPACName,CanonicalSMILES,InChIKey/JSON`,
        )
        const propertyResult = await fetchJson(propertyUrl.toString())
        if (propertyResult.status === 404 || !propertyResult.json?.PropertyTable?.Properties?.length) {
          return {
            content: [{ type: 'text', text: `未在 PubChem 找到化学品：${chemical}。请提供英文名称或 CAS 号，例如 ethanol 或 64-17-5。` }],
            isError: true,
          }
        }
        const property = propertyResult.json.PropertyTable.Properties[0]
        const cid = property.CID

        let ghs = null
        try {
          const viewUrl = new URL(`${PUBCHEM_WEB}/rest/pug_view/data/compound/${cid}/JSON`)
          viewUrl.searchParams.set('heading', 'GHS Classification')
          const viewResult = await fetchJson(viewUrl.toString())
          ghs = viewResult.status === 200 && viewResult.json ? parseGhs(viewResult.json) : null
        } catch (ghsError) {
          // 理化性质已经查到，GHS 接口临时失败时仍然返回基础信息。
          console.warn(`[safety] GHS lookup failed for ${resolvedName}:`, ghsError.message || ghsError)
        }

        const text = formatChemicalInfo(property, resolvedName, input, cid, ghs)
        console.log(`[safety] ${chemical} -> ${resolvedName} (CID ${cid}), GHS=${ghs ? 'yes' : 'no'}`)
        return { content: [{ type: 'text', text }] }
      } catch (error) {
        console.error('[safety] query failed:', error)
        return {
          content: [{ type: 'text', text: `查询化学品安全信息失败：${error.message || error}` }],
          isError: true,
        }
      }
    },
  )

  return server
}

const app = express()
app.use(express.json({ limit: '2mb' }))
const transports = new Map()

app.get('/health', (_req, res) => {
  res.json({ ok: true, service: SERVICE_NAME, sessions: transports.size })
})

// MCP 旧版 HTTP+SSE transport：GET /sse 建立事件流，服务端返回 /messages 事件
app.get('/sse', async (_req, res) => {
  try {
    const transport = new SSEServerTransport('/messages', res)
    transports.set(transport.sessionId, transport)
    transport.onclose = () => {
      transports.delete(transport.sessionId)
    }
    const server = createServer()
    await server.connect(transport)
    console.log(`[mcp] SSE connected: ${transport.sessionId}`)
  } catch (error) {
    console.error('[mcp] SSE connection failed:', error)
    if (!res.headersSent) {
      res.status(500).end()
    }
  }
})

app.post('/messages', async (req, res) => {
  const sessionId = req.query.sessionId
  const transport = transports.get(String(sessionId || ''))
  if (!transport) {
    res.status(404).json({ error: 'Unknown or expired MCP session' })
    return
  }
  try {
    await transport.handlePostMessage(req, res, req.body)
  } catch (error) {
    console.error('[mcp] message handling failed:', error)
    if (!res.headersSent) {
      res.status(500).end()
    }
  }
})

app.listen(PORT, HOST, () => {
  console.log(`lab-safety-mcp listening on http://${HOST}:${PORT}/sse`)
  console.log(`health check: http://${HOST}:${PORT}/health`)
})
