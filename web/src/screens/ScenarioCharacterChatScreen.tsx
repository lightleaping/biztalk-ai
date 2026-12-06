import React, { useState } from 'react';
import { Button } from '../components/ui/button';
import { ArrowLeft, Send } from 'lucide-react';
import { apiClient } from '../lib/api';
import { ImageWithFallback } from '../components/figma/ImageWithFallback';
import { characterPortrait } from '../lib/visual-assets';

interface Character {
  id: string;
  name: string;
  role: string;
  emoji: string;
  avatarUrl?: string;
  currentLikability: number;
  relationshipLevel: string;
}

interface Message {
  id: number;
  sender: 'user' | 'character';
  text: string;
  timestamp: Date;
  relationshipNote?: string;
}

interface ScenarioCharacterChatScreenProps {
  character: Character;
  sessionId?: string | null;
  onBack: () => void;
  onRelationshipChange?: (likability: number, relationshipLevel: string) => void;
}

export function ScenarioCharacterChatScreen({ character, sessionId, onBack, onRelationshipChange }: ScenarioCharacterChatScreenProps) {
  const [messages, setMessages] = useState<Message[]>([{ id: 1, sender: 'character', text: `Hi, I'm ${character.name}. It was good working with you. What would you like to talk about?`, timestamp: new Date() }]);
  const [inputText, setInputText] = useState('');
  const [sending, setSending] = useState(false);
  const [error, setError] = useState('');
  const [currentLikability, setCurrentLikability] = useState(character.currentLikability);
  const [relationshipLevel, setRelationshipLevel] = useState(character.relationshipLevel);

  const handleSend = async () => {
    if (!inputText.trim() || sending) return;

    // Add user message
    const userMessage: Message = {
      id: Date.now(),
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
        sessionId: sessionId || undefined,
        characterKey: character.id,
      });
      const interaction = result.data?.interaction;
      if (!result.success || !interaction) throw new Error(result.error || 'AI 응답을 받지 못했습니다.');
      const parsedLikability = Number(interaction.newLikability);
      const nextLikability = Number.isFinite(parsedLikability) ? Math.max(0, Math.min(100, Math.round(parsedLikability))) : currentLikability;
      const nextLevel = String(interaction.relationshipStatus || relationshipLevel);
      setCurrentLikability(nextLikability);
      setRelationshipLevel(nextLevel);
      onRelationshipChange?.(nextLikability, nextLevel);
      const characterMessage: Message = {
        id: Date.now() + 1,
        sender: 'character',
        text: interaction.characterResponse,
        timestamp: new Date(),
        relationshipNote: String(interaction.changeReason || '')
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
      <div className="relative z-10 px-6 py-5 bg-black/40 backdrop-blur-md border-b border-white/10">
        <div className="flex items-center gap-4">
          <button
            onClick={onBack}
            className="flex h-12 w-12 items-center justify-center hover:bg-white/10 rounded-xl transition-colors"
          >
            <ArrowLeft size={20} className="text-white" />
          </button>
          <div className="flex min-w-0 flex-1 items-center gap-3">
            <ImageWithFallback src={characterPortrait(character.name, character.avatarUrl, character.id)} alt={`${character.name} 프로필 사진`} className="h-12 w-12 rounded-full border-2 border-white/40 object-cover" />
            <div className="min-w-0">
              <h3 className="break-words text-lg font-semibold text-white">{character.name}</h3>
              <p className="break-words text-sm leading-6 text-white/75">{character.role} • {relationshipLevel} • 호감도 {Number.isFinite(currentLikability) ? currentLikability : character.currentLikability}%</p>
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
                className={`max-w-[85%] rounded-xl p-3 sm:max-w-[70%] ${
                  message.sender === 'user'
                    ? 'bg-primary text-white rounded-br-sm'
                    : 'bg-white/10 text-white border border-white/20 rounded-bl-sm'
                }`}
              >
                <p className="whitespace-pre-wrap break-words text-base leading-7">{message.text}</p>
                {message.relationshipNote && <p className="mt-2 pt-2 border-t border-white/15 text-xs text-white/70">관계 변화 근거: {message.relationshipNote}</p>}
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
            className="min-h-14 flex-1 bg-white/10 border border-white/20 rounded-2xl px-4 py-3 text-base text-white placeholder:text-white/55 focus:outline-none focus:border-accent focus:bg-white/15 transition-all"
          />
          <Button
            onClick={() => void handleSend()}
            disabled={!inputText.trim() || sending}
            className="min-h-14 min-w-14 bg-accent hover:bg-accent/90 disabled:bg-white/10 disabled:text-white/40 text-white px-4 rounded-2xl transition-all disabled:cursor-not-allowed"
          >
            <Send size={18} />
          </Button>
        </div>
      </div>

      {error && <div className="absolute bottom-20 left-1/2 z-20 w-[min(90%,36rem)] -translate-x-1/2 rounded-xl bg-red-600/95 p-3 text-sm text-white" role="alert">{error}</div>}
    </div>
  );
}
