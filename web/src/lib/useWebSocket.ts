import { useEffect, useState, useCallback } from 'react';
import { webSocketService, NotificationMessage, SessionUpdateMessage, ChatMessage, SpeechResultMessage, AIFeedbackMessage } from '../lib/websocket';

// Hook for notifications
export function useNotifications(userId?: string) {
  const [notifications, setNotifications] = useState<NotificationMessage[]>([]);
  const [unreadCount, setUnreadCount] = useState(0);

  useEffect(() => {
    if (!userId) return;

    const unsubscribe = userId 
      ? webSocketService.subscribeToUserNotifications(userId, (notification) => {
          setNotifications(prev => [notification, ...prev]);
          if (!notification.read) {
            setUnreadCount(prev => prev + 1);
          }
        })
      : webSocketService.subscribeToNotifications((notification) => {
          setNotifications(prev => [notification, ...prev]);
          if (!notification.read) {
            setUnreadCount(prev => prev + 1);
          }
        });

    return unsubscribe;
  }, [userId]);

  const markAsRead = useCallback((notificationId: string) => {
    setNotifications(prev => 
      prev.map(notification => 
        notification.id === notificationId 
          ? { ...notification, read: true }
          : notification
      )
    );
    setUnreadCount(prev => Math.max(0, prev - 1));
  }, []);

  const clearNotifications = useCallback(() => {
    setNotifications([]);
    setUnreadCount(0);
  }, []);

  return {
    notifications,
    unreadCount,
    markAsRead,
    clearNotifications
  };
}

// Hook for session updates
export function useSessionUpdates(userId?: string) {
  const [sessionUpdates, setSessionUpdates] = useState<SessionUpdateMessage[]>([]);
  const [currentSession, setCurrentSession] = useState<SessionUpdateMessage | null>(null);

  useEffect(() => {
    if (!userId) return;

    const unsubscribe = userId
      ? webSocketService.subscribeToUserSessionUpdates(userId, (update) => {
          setSessionUpdates(prev => [update, ...prev]);
          setCurrentSession(update);
        })
      : webSocketService.subscribeToSessionUpdates((update) => {
          setSessionUpdates(prev => [update, ...prev]);
          setCurrentSession(update);
        });

    return unsubscribe;
  }, [userId]);

  return {
    sessionUpdates,
    currentSession
  };
}

// Hook for chat
export function useChat() {
  const [messages, setMessages] = useState<ChatMessage[]>([]);
  const [isConnected, setIsConnected] = useState(false);

  useEffect(() => {
    const unsubscribe = webSocketService.subscribeToChat((message) => {
      setMessages(prev => [...prev, message]);
    });

    // Check connection status
    const checkConnection = () => {
      setIsConnected(webSocketService.isConnected());
    };

    checkConnection();
    const interval = setInterval(checkConnection, 1000);

    return () => {
      unsubscribe();
      clearInterval(interval);
    };
  }, []);

  const sendMessage = useCallback((message: Omit<ChatMessage, 'id' | 'timestamp'>) => {
    const chatMessage: ChatMessage = {
      ...message,
      id: `msg_${Date.now()}`,
      timestamp: new Date().toISOString()
    };
    
    webSocketService.sendChatMessage(chatMessage);
  }, []);

  const clearMessages = useCallback(() => {
    setMessages([]);
  }, []);

  return {
    messages,
    isConnected,
    sendMessage,
    clearMessages
  };
}

// Hook for speech results
export function useSpeechResults() {
  const [speechResults, setSpeechResults] = useState<SpeechResultMessage[]>([]);
  const [latestResult, setLatestResult] = useState<SpeechResultMessage | null>(null);

  useEffect(() => {
    const unsubscribe = webSocketService.subscribeToSpeechResults((result) => {
      setSpeechResults(prev => [result, ...prev]);
      setLatestResult(result);
    });

    return unsubscribe;
  }, []);

  return {
    speechResults,
    latestResult
  };
}

// Hook for AI feedback
export function useAIFeedback() {
  const [feedbackMessages, setFeedbackMessages] = useState<AIFeedbackMessage[]>([]);
  const [latestFeedback, setLatestFeedback] = useState<AIFeedbackMessage | null>(null);

  useEffect(() => {
    const unsubscribe = webSocketService.subscribeToAIFeedback((feedback) => {
      setFeedbackMessages(prev => [feedback, ...prev]);
      setLatestFeedback(feedback);
    });

    return unsubscribe;
  }, []);

  return {
    feedbackMessages,
    latestFeedback
  };
}

// Hook for WebSocket connection status
export function useWebSocketStatus() {
  const [isConnected, setIsConnected] = useState(false);
  const [isInitialized, setIsInitialized] = useState(false);

  useEffect(() => {
    const checkStatus = () => {
      setIsConnected(webSocketService.isConnected());
      setIsInitialized(webSocketService.isInitialized);
    };

    checkStatus();
    const interval = setInterval(checkStatus, 1000);

    return () => clearInterval(interval);
  }, []);

  const initialize = useCallback(async (userId: string) => {
    try {
      await webSocketService.initialize(userId);
      setIsInitialized(true);
    } catch (error) {
      console.error('Failed to initialize WebSocket:', error);
      throw error;
    }
  }, []);

  const disconnect = useCallback(() => {
    webSocketService.disconnect();
    setIsInitialized(false);
    setIsConnected(false);
  }, []);

  return {
    isConnected,
    isInitialized,
    initialize,
    disconnect
  };
}
