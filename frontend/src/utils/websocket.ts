import { ref } from 'vue'
import type { WsMessage } from '@/types'

type MessageHandler = (message: WsMessage) => void

class WebSocketClient {
  private ws: WebSocket | null = null
  private url: string = ''
  private token: string = ''
  private heartbeatTimer: ReturnType<typeof setInterval> | null = null
  private reconnectTimer: ReturnType<typeof setTimeout> | null = null
  private reconnectAttempts: number = 0
  private maxReconnectAttempts: number = 5
  private handlers: Map<string, Set<MessageHandler>> = new Map()

  connected = ref(false)

  connect(token: string) {
    this.token = token
    this.url = `ws://${window.location.hostname}:8081/ws?token=${token}`
    this.doConnect()
  }

  private doConnect() {
    if (this.ws?.readyState === WebSocket.OPEN) return

    this.ws = new WebSocket(this.url)

    this.ws.onopen = () => {
      this.connected.value = true
      this.reconnectAttempts = 0
      this.startHeartbeat()
    }

    this.ws.onmessage = (event) => {
      try {
        const message: WsMessage = JSON.parse(event.data)
        if (message.type === 'PONG') return
        this.notifyHandlers(message.taskId, message)
      } catch {
        // ignore parse error
      }
    }

    this.ws.onclose = () => {
      this.connected.value = false
      this.stopHeartbeat()
      this.tryReconnect()
    }

    this.ws.onerror = () => {
      this.ws?.close()
    }
  }

  private startHeartbeat() {
    this.stopHeartbeat()
    this.heartbeatTimer = setInterval(() => {
      if (this.ws?.readyState === WebSocket.OPEN) {
        this.ws.send(JSON.stringify({ action: 'PING' }))
      }
    }, 30000)
  }

  private stopHeartbeat() {
    if (this.heartbeatTimer) {
      clearInterval(this.heartbeatTimer)
      this.heartbeatTimer = null
    }
  }

  private tryReconnect() {
    if (this.reconnectAttempts >= this.maxReconnectAttempts) return
    this.reconnectAttempts++
    this.reconnectTimer = setTimeout(() => {
      this.doConnect()
    }, 3000 * this.reconnectAttempts)
  }

  subscribe(taskId: string, handler: MessageHandler) {
    if (!this.handlers.has(taskId)) {
      this.handlers.set(taskId, new Set())
    }
    this.handlers.get(taskId)!.add(handler)

    if (this.ws?.readyState === WebSocket.OPEN) {
      this.ws.send(JSON.stringify({ action: 'SUBSCRIBE', taskId }))
    }
  }

  unsubscribe(taskId: string, handler: MessageHandler) {
    this.handlers.get(taskId)?.delete(handler)
    if (this.handlers.get(taskId)?.size === 0) {
      this.handlers.delete(taskId)
    }
  }

  private notifyHandlers(taskId: string, message: WsMessage) {
    this.handlers.get(taskId)?.forEach((handler) => handler(message))
  }

  disconnect() {
    this.stopHeartbeat()
    if (this.reconnectTimer) {
      clearTimeout(this.reconnectTimer)
    }
    this.ws?.close()
    this.ws = null
    this.connected.value = false
  }
}

export const wsClient = new WebSocketClient()
