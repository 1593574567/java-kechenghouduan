/**
 * 实验室天气 MCP Server（SSE transport）
 *
 * 用 Open-Meteo 免费公开接口提供真实天气查询，作为“接入 MCP 服务”的加分项演示。
 * 启动：npm install && npm start，默认监听 http://127.0.0.1:3050/sse。
 */
import express from 'express'
import { McpServer } from '@modelcontextprotocol/sdk/server/mcp.js'
import { SSEServerTransport } from '@modelcontextprotocol/sdk/server/sse.js'
import { z } from 'zod'

const PORT = Number(process.env.PORT || 3050)
const HOST = process.env.HOST || '127.0.0.1'

const WEATHER_TEXT = {
  0: '晴',
  1: '基本晴朗',
  2: '多云',
  3: '阴',
  45: '雾',
  48: '冻雾',
  51: '小毛毛雨',
  53: '中等毛毛雨',
  55: '大毛毛雨',
  56: '冻毛毛雨',
  57: '强冻毛毛雨',
  61: '小雨',
  63: '中雨',
  65: '大雨',
  66: '冻雨',
  67: '强冻雨',
  71: '小雪',
  73: '中雪',
  75: '大雪',
  77: '雪粒',
  80: '小阵雨',
  81: '中阵雨',
  82: '大阵雨',
  85: '小阵雪',
  86: '大阵雪',
  95: '雷雨',
  96: '雷雨伴小冰雹',
  99: '雷雨伴大冰雹',
}

function weatherText(code) {
  return WEATHER_TEXT[code] || `未知天气代码（${code}）`
}

function createServer() {
  const server = new McpServer({
    name: 'lab-weather-mcp',
    version: '1.0.0',
  })

  server.registerTool(
    'query_city_weather',
    {
      title: '查询城市天气',
      description:
        '查询指定城市的实时天气，返回气温、相对湿度、风速、天气状况和观测时间。数据来自 Open-Meteo 外部接口。实验室设备搬运、户外实验或实验室环境安排时可使用。',
      inputSchema: {
        city: z.string().min(1).describe('城市名称，例如：北京、上海、武汉'),
      },
    },
    async ({ city }) => {
      try {
        const geoUrl = new URL('https://geocoding-api.open-meteo.com/v1/search')
        geoUrl.searchParams.set('name', city.trim())
        geoUrl.searchParams.set('count', '1')
        geoUrl.searchParams.set('language', 'zh')
        geoUrl.searchParams.set('format', 'json')
        const geoResp = await fetch(geoUrl, { signal: AbortSignal.timeout(15000) })
        if (!geoResp.ok) {
          throw new Error(`地理编码接口返回 HTTP ${geoResp.status}`)
        }
        const geoData = await geoResp.json()
        if (!geoData.results || geoData.results.length === 0) {
          return { content: [{ type: 'text', text: `未找到城市：${city}` }], isError: true }
        }
        const place = geoData.results[0]

        const weatherUrl = new URL('https://api.open-meteo.com/v1/forecast')
        weatherUrl.searchParams.set('latitude', String(place.latitude))
        weatherUrl.searchParams.set('longitude', String(place.longitude))
        weatherUrl.searchParams.set(
          'current',
          'temperature_2m,relative_humidity_2m,weather_code,wind_speed_10m',
        )
        weatherUrl.searchParams.set('timezone', 'auto')
        const weatherResp = await fetch(weatherUrl, { signal: AbortSignal.timeout(15000) })
        if (!weatherResp.ok) {
          throw new Error(`天气接口返回 HTTP ${weatherResp.status}`)
        }
        const weatherData = await weatherResp.json()
        const current = weatherData.current || {}

        const placeName = [place.country, place.admin1, place.name].filter(Boolean).join(' / ')
        const text = [
          `城市：${placeName}`,
          `当前天气：${weatherText(current.weather_code)}`,
          `气温：${current.temperature_2m} ℃`,
          `相对湿度：${current.relative_humidity_2m} %`,
          `风速：${current.wind_speed_10m} km/h`,
          `观测时间：${current.time || '未知'}`,
          '数据来源：Open-Meteo（外部接口）',
        ].join('\n')

        // 在服务端日志留一份外部查询记录，便于演示和排障
        console.log(`[weather] ${city} -> ${current.temperature_2m}℃ ${weatherText(current.weather_code)}`)
        return { content: [{ type: 'text', text }] }
      } catch (error) {
        console.error('[weather] query failed:', error)
        return {
          content: [{ type: 'text', text: `查询天气失败：${error.message || error}` }],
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
  res.json({ ok: true, service: 'lab-weather-mcp', sessions: transports.size })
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

// 客户端通过该地址 POST JSON-RPC 消息，服务端通过 SSE 通道回传响应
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
  console.log(`lab-weather-mcp listening on http://${HOST}:${PORT}/sse`)
  console.log(`health check: http://${HOST}:${PORT}/health`)
})
