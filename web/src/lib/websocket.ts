// WebSocket client for real-time updates
class WebSocketClient {
  private ws: WebSocket | null = null;
  private reconnectAttempts = 0;
  private maxReconnectAttempts = 5;
  private reconnectInterval = 1000;
  private url: string;
  private listeners: Map<string, Function[]> = new Map();

  constructor(url: string) {
    this.url = url;
  }

  connect(): Promise<void> {
    return new Promise((resolve, reject) => {
      try {
        this.ws = new WebSocket(this.url);

        this.ws.onopen = () => {
          console.log('WebSocket connected');
          this.reconnectAttempts = 0;
          resolve();
        };

        this.ws.onmessage = (event) => {
          try {
            const data = JSON.parse(event.data);
            this.handleMessage(data);
          } catch (error) {
            console.error('Failed to parse WebSocket message:', error);
          }
        };

        this.ws.onclose = (event) => {
          console.log('WebSocket disconnected:', event.code, event.reason);
          this.handleReconnect();
        };

        this.ws.onerror = (error) => {
          console.error('WebSocket error:', error);
          reject(error);
        };
      } catch (error) {
        reject(error);
      }
    });
  }

  private handleReconnect() {
    if (this.reconnectAttempts < this.maxReconnectAttempts) {
      this.reconnectAttempts++;
      console.log(`Attempting to reconnect (${this.reconnectAttempts}/${this.maxReconnectAttempts})`);
      
      setTimeout(() => {
        this.connect().catch(console.error);
      }, this.reconnectInterval * this.reconnectAttempts);
    } else {
      console.error('Max reconnection attempts reached');
    }
  }

  private handleMessage(data: any) {
    const { type, payload } = data;
    const listeners = this.listeners.get(type) || [];
    
    listeners.forEach(listener => {
      try {
        listener(payload);
      } catch (error) {
        console.error('Error in WebSocket listener:', error);
      }
    });
  }

  send(type: string, payload: any) {
    if (this.ws && this.ws.readyState === WebSocket.OPEN) {
      this.ws.send(JSON.stringify({ type, payload }));
    } else {
      console.warn('WebSocket is not connected');
    }
  }

  subscribe(type: string, callback: Function) {
    if (!this.listeners.has(type)) {
      this.listeners.set(type, []);
    }
    this.listeners.get(type)!.push(callback);

    // Return unsubscribe function
    return () => {
      const listeners = this.listeners.get(type);
      if (listeners) {
        const index = listeners.indexOf(callback);
        if (index > -1) {
          listeners.splice(index, 1);
        }
      }
    };
  }

  disconnect() {
    if (this.ws) {
      this.ws.close();
      this.ws = null;
    }
  }

  isConnected(): boolean {
    return this.ws !== null && this.ws.readyState === WebSocket.OPEN;
  }
}

// WebSocket message types
export interface NotificationMessage {
  id: string;
  userId: string;
  type: string;
  title: string;
  message: string;
  timestamp: string;
  read: boolean;
  data?: any;
}

export interface SessionUpdateMessage {
  sessionId: string;
  userId: string;
  status: string;
  progress: number;
  currentStage: string;
  timestamp: string;
  data?: any;
}

export interface ChatMessage {
  id: string;
  userId: string;
  username: string;
  message: string;
  timestamp: string;
  type: string;
}

export interface SpeechResultMessage {
  sessionId: string;
  userId: string;
  text: string;
  confidence: number;
  language: string;
  timestamp: string;
}

export interface AIFeedbackMessage {
  sessionId: string;
  userId: string;
  userResponse: string;
  feedback: any;
  timestamp: string;
}

// WebSocket service singleton
class WebSocketService {
  private client: WebSocketClient | null = null;
  private isInitialized = false;

  async initialize(userId: string): Promise<void> {
    if (this.isInitialized) {
      return;
    }

    const wsUrl = `ws://localhost:8080/ws?userId=${userId}`;
    this.client = new WebSocketClient(wsUrl);
    
    try {
      await this.client.connect();
      this.isInitialized = true;
      console.log('WebSocket service initialized');
    } catch (error) {
      console.error('Failed to initialize WebSocket service:', error);
      throw error;
    }
  }

  // Notification methods
  subscribeToNotifications(callback: (notification: NotificationMessage) => void) {
    if (!this.client) {
      console.warn('WebSocket client not initialized');
      return () => {};
    }
    return this.client.subscribe('notification', callback);
  }

  subscribeToUserNotifications(userId: string, callback: (notification: NotificationMessage) => void) {
    if (!this.client) {
      console.warn('WebSocket client not initialized');
      return () => {};
    }
    return this.client.subscribe(`user-notification-${userId}`, callback);
  }

  // Session update methods
  subscribeToSessionUpdates(callback: (update: SessionUpdateMessage) => void) {
    if (!this.client) {
      console.warn('WebSocket client not initialized');
      return () => {};
    }
    return this.client.subscribe('session-update', callback);
  }

  subscribeToUserSessionUpdates(userId: string, callback: (update: SessionUpdateMessage) => void) {
    if (!this.client) {
      console.warn('WebSocket client not initialized');
      return () => {};
    }
    return this.client.subscribe(`user-session-${userId}`, callback);
  }

  // Chat methods
  subscribeToChat(callback: (message: ChatMessage) => void) {
    if (!this.client) {
      console.warn('WebSocket client not initialized');
      return () => {};
    }
    return this.client.subscribe('chat', callback);
  }

  sendChatMessage(message: ChatMessage) {
    if (!this.client) {
      console.warn('WebSocket client not initialized');
      return;
    }
    this.client.send('chat', message);
  }

  // Speech methods
  subscribeToSpeechResults(callback: (result: SpeechResultMessage) => void) {
    if (!this.client) {
      console.warn('WebSocket client not initialized');
      return () => {};
    }
    return this.client.subscribe('speech-result', callback);
  }

  // AI Feedback methods
  subscribeToAIFeedback(callback: (feedback: AIFeedbackMessage) => void) {
    if (!this.client) {
      console.warn('WebSocket client not initialized');
      return () => {};
    }
    return this.client.subscribe('ai-feedback', callback);
  }

  // Utility methods
  isConnected(): boolean {
    return this.client ? this.client.isConnected() : false;
  }

  disconnect() {
    if (this.client) {
      this.client.disconnect();
      this.client = null;
      this.isInitialized = false;
    }
  }
}

// Export singleton instance
export const webSocketService = new WebSocketService();
export default WebSocketClient;
