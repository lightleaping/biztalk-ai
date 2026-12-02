import React, { useState } from 'react';
import { Button } from '../components/ui/button';
import { ArrowLeft, Send } from 'lucide-react';
import { apiClient } from '../lib/api';

interface Character {
  id: string;
  name: string;
  role: string;
  emoji: string;
  currentLikability: number;
  relationshipLevel: string;
}

interface Message {
  id: number;
  sender: 'user' | 'character';
  text: string;
  timestamp: Date;
}

interface ScenarioCharacterChatScreenProps {
  character: Character;
  onBack: () => void;
  onRelationshipChange?: (likability: number, relationshipLevel: string) => void;
}

export function ScenarioCharacterChatScreen({ character, onBack, onRelationshipChange }: ScenarioCharacterChatScreenProps) {
  const [messages, setMessages] = useState<Message[]>([]);
  const [inputText, setInputText] = useState('');
  const [sending, setSending] = useState(false);
  const [error, setError] = useState('');
  const [currentLikability, setCurrentLikability] = useState(character.currentLikability);
  const [relationshipLevel, setRelationshipLevel] = useState(character.relationshipLevel);

  const handleSend = async () => {
    if (!inputText.trim() || sending) return;

    // Add user message
    const userMessage: Message = {
      id: messages.length + 1,
      sender: 'user',
      text: inputText,
      timestamp: new Date()
    };
    setMessages(prev => [...prev, userMessage]);
    setInputText('');
    setSending(true); setError('');
    try {
      const result = await apiClient.interactWithCharacter({
        userId: Number(localStorage.getItem('userId') || '0'),
        characterName: character.name,
        characterRole: character.role,
        characterLikability: currentLikability,
        userMessage: userMessage.text,
        context: 'completed-scenario-reflection',
        inputMethod: 'text',
      });
      const interaction = result.data?.interaction;
      if (!result.success || !interaction) throw new Error(result.error || 'AI 응답을 받지 못했습니다.');
      const nextLikability = Number(interaction.newLikability ?? currentLikability);
      const nextLevel = String(interaction.relationshipStatus || relationshipLevel);
      setCurrentLikability(nextLikability);
      setRelationshipLevel(nextLevel);
      onRelationshipChange?.(nextLikability, nextLevel);
      const characterMessage: Message = {
        id: messages.length + 2,
        sender: 'character',
        text: interaction.characterResponse,
        timestamp: new Date()
      };
      setMessages(prev => [...prev, characterMessage]);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'AI 응답 생성에 실패했습니다.');
    } finally {
      setSending(false);
    }
  };

  return (
    <div className="relative w-full h-full bg-gradient-to-br from-slate-900 via-slate-800 to-slate-900 overflow-hidden">
      {/* Header */}
      <div className="relative z-10 px-6 py-4 bg-black/40 backdrop-blur-md border-b border-white/10">
        <div className="flex items-center gap-4">
          <button
            onClick={onBack}
            className="p-2 hover:bg-white/10 rounded-lg transition-colors"
          >
            <ArrowLeft size={20} className="text-white" />
          </button>
          <div className="flex items-center gap-3 flex-1">
            <div className="text-3xl">{character.emoji}</div>
            <div>
              <h3 className="text-white">{character.name}</h3>
              <p className="text-white/60 text-sm">{character.role} • {relationshipLevel} • 호감도 {currentLikability}%</p>
            </div>
          </div>
        </div>
      </div>

      {/* Messages Area */}
      <div className="relative z-10 h-[calc(100%-140px)] overflow-y-auto p-6">
        <div className="max-w-3xl mx-auto space-y-4">
          {messages.map((message) => (
            <div
              key={message.id}
              className={`flex ${message.sender === 'user' ? 'justify-end' : 'justify-start'} animate-in fade-in slide-in-from-bottom-2`}
            >
              <div
                className={`max-w-[70%] p-3 rounded-xl ${
                  message.sender === 'user'
                    ? 'bg-primary text-white rounded-br-sm'
                    : 'bg-white/10 text-white border border-white/20 rounded-bl-sm'
                }`}
              >
                <p className="text-sm">{message.text}</p>
              </div>
            </div>
          ))}
        </div>
      </div>

      {/* Input Area */}
      <div className="absolute bottom-0 left-0 right-0 z-10 px-6 py-4 bg-black/40 backdrop-blur-md border-t border-white/10">
        <div className="max-w-3xl mx-auto flex items-center gap-3">
          <input
            type="text"
            value={inputText}
            onChange={(e) => setInputText(e.target.value)}
            onKeyPress={(e) => e.key === 'Enter' && void handleSend()}
            placeholder="영어로 답변을 입력하세요"
            className="flex-1 bg-white/10 border border-white/20 rounded-lg px-4 py-3 text-white placeholder:text-white/40 focus:outline-none focus:border-accent focus:bg-white/15 transition-all"
          />
          <Button
            onClick={() => void handleSend()}
            disabled={!inputText.trim() || sending}
            className="bg-accent hover:bg-accent/90 disabled:bg-white/10 disabled:text-white/40 text-white px-6 py-3 rounded-lg transition-all disabled:cursor-not-allowed"
          >
            <Send size={18} />
          </Button>
        </div>
      </div>

      {error && <div className="absolute bottom-20 left-1/2 z-20 w-[min(90%,36rem)] -translate-x-1/2 rounded-xl bg-red-600/95 p-3 text-sm text-white" role="alert">{error}</div>}
    </div>
  );
}
