import React, { useState, useRef, useEffect } from 'react';
import { ArrowLeft, Send, Heart, TrendingUp, TrendingDown } from 'lucide-react';
import { Input } from '../components/ui/input';
import { Button } from '../components/ui/button';
import { Progress } from '../components/ui/progress';
import { ImageWithFallback } from '../components/figma/ImageWithFallback';
import { apiClient, type CharacterRecord } from '../lib/api';
import { characterPortrait } from '../lib/visual-assets';

interface Message {
  id: number;
  sender: 'user' | 'character';
  text: string;
  likabilityChange?: number;
  timestamp: Date;
}

interface CharacterChatScreenProps {
  characterId: string;
  onBack: () => void;
}

export function CharacterChatScreen({ characterId, onBack }: CharacterChatScreenProps) {
  const isSelfMode = characterId === 'self';
  
  const [messages, setMessages] = useState<Message[]>([]);
  const [inputText, setInputText] = useState('');
  const [likability, setLikability] = useState(50);
  const [likabilityChange, setLikabilityChange] = useState<number | null>(null);
  const [serverCharacter, setServerCharacter] = useState<CharacterRecord | null>(null);
  const [error, setError] = useState('');
  const [sending, setSending] = useState(false);
  const messagesEndRef = useRef<HTMLDivElement>(null);

  const character = isSelfMode
    ? { name: 'AI Coach', role: 'Self-Reflection', avatar: 'https://api.dicebear.com/9.x/personas/svg?seed=AI-Coach' }
    : serverCharacter
      ? { name: serverCharacter.name, role: serverCharacter.role, avatar: characterPortrait(serverCharacter.name, serverCharacter.avatarUrl) }
      : null;

  useEffect(() => {
    if (isSelfMode) return;
    void apiClient.getActiveCharacters().then(async result => {
      const found = result.data?.find(item => String(item.id) === characterId) || null;
      setServerCharacter(found);
      if (found) {
        const userId = Number(localStorage.getItem('userId') || '0');
        const relationships = userId ? await apiClient.getCharacterRelationships(userId) : null;
        const relationship = relationships?.data?.find((item) => String(item.characterId) === characterId);
        setLikability(Math.round(relationship?.likability ?? found.initialLikability ?? 50));
      }
      else setError('캐릭터 정보를 찾을 수 없습니다.');
    }).catch(() => setError('캐릭터 정보를 불러오지 못했습니다.'));
  }, [characterId, isSelfMode]);

  const scrollToBottom = () => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  };

  useEffect(() => {
    scrollToBottom();
  }, [messages]);

  const handleSend = async () => {
    if (!inputText.trim() || !character || sending) return;
    const submittedText = inputText.trim();

    // Add user message
    const userMessage: Message = {
      id: messages.length + 1,
      sender: 'user',
      text: submittedText,
      timestamp: new Date(),
    };

    setMessages(prev => [...prev, userMessage]);
    setInputText('');

    setSending(true); setError('');
    const userId = Number(localStorage.getItem('userId') || '0');
    try {
      const result = await apiClient.interactWithCharacter({ userId, characterId: isSelfMode ? undefined : Number(characterId), characterName: character.name, characterRole: character.role, characterLikability: likability, userMessage: submittedText, context: isSelfMode ? 'self-reflection-coaching' : 'free-character-chat', inputMethod: 'text' });
      const interaction = result.data?.interaction;
      if (!result.success || !interaction) throw new Error(result.error || 'AI 캐릭터 응답을 받지 못했습니다.');
      const response = { text: interaction.characterResponse, likabilityChange: isSelfMode ? 0 : interaction.likabilityChange };
      
      const characterMessage: Message = {
        id: messages.length + 2,
        sender: 'character',
        text: response.text,
        likabilityChange: response.likabilityChange,
        timestamp: new Date(),
      };

      setMessages(prev => [...prev, characterMessage]);

      // Update likability (only for non-self mode)
      if (!isSelfMode && response.likabilityChange !== 0) {
        setLikability(response.newLikability);

        // Show likability change notification
        setLikabilityChange(response.likabilityChange);
        setTimeout(() => setLikabilityChange(null), 3000);
      }
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'AI 응답 생성에 실패했습니다.');
    } finally {
      setSending(false);
    }
  };

  const handleKeyPress = (e: React.KeyboardEvent) => {
    if (e.key === 'Enter' && !e.shiftKey) {
      e.preventDefault();
      handleSend();
    }
  };

  if (!character) {
    return <div className="h-full flex items-center justify-center p-6 bg-background"><div className="text-center"><p className="text-gray-600">{error || '캐릭터 정보를 불러오는 중입니다...'}</p><Button variant="outline" className="mt-4" onClick={onBack}>돌아가기</Button></div></div>;
  }

  return (
    <div className="h-full w-full flex flex-col bg-background">
      {/* Header */}
      <div className="px-6 pt-6 pb-4 bg-white border-b border-gray-200">
        <div className="flex items-center gap-4 mb-4">
          <button onClick={onBack} className="p-2 -ml-2">
            <ArrowLeft size={24} />
          </button>
          <div className={`w-12 h-12 rounded-full overflow-hidden border-2 ${
            isSelfMode ? 'border-primary ring-2 ring-primary/20' : 'border-gray-200'
          }`}>
            <ImageWithFallback
              src={character.avatar}
              alt={character.name}
              className="w-full h-full object-cover"
            />
          </div>
          <div className="flex-1">
            <h3>{character.name}</h3>
            <p className="text-sm text-gray-500">{character.role}</p>
            {isSelfMode && (
              <p className="text-xs text-purple-600 mt-1">✨ 연습 모드</p>
            )}
          </div>
          {!isSelfMode && (
            <div className="flex items-center gap-2">
              <Heart size={20} className="text-red-500 fill-red-500" />
              <span className="text-sm">{likability}%</span>
            </div>
          )}
        </div>

        {/* Likability Progress - Only for non-self mode */}
        {!isSelfMode && (
          <>
            <div className="space-y-2">
              <div className="flex items-center justify-between text-xs text-gray-600">
                <span>호감도</span>
                <span>{likability}%</span>
              </div>
              <Progress value={likability} className="h-2" />
            </div>

            {/* Likability Change Notification */}
            {likabilityChange !== null && (
              <div className={`mt-3 flex items-center justify-center gap-2 p-2 rounded-lg animate-in fade-in slide-in-from-top-2 ${
                likabilityChange > 0 ? 'bg-green-50 text-green-700' : 'bg-red-50 text-red-700'
              }`}>
                {likabilityChange > 0 ? (
                  <TrendingUp size={16} />
                ) : (
                  <TrendingDown size={16} />
                )}
                <span className="text-sm">
                  호감도 {likabilityChange > 0 ? '+' : ''}{likabilityChange}
                </span>
              </div>
            )}
          </>
        )}

        {/* Self-Reflection Info */}
        {isSelfMode && (
          <div className="mt-3 flex items-center justify-center gap-2 p-3 rounded-lg bg-purple-50 border border-purple-100">
            <span className="text-sm text-purple-700">
              💭 나 자신과 비즈니스 대화를 연습해 보세요
            </span>
          </div>
        )}
      </div>

      {/* Messages */}
      <div className="flex-1 overflow-y-auto p-6 space-y-4">
        {messages.map((message) => (
          <div
            key={message.id}
            className={`flex gap-3 ${message.sender === 'user' ? 'flex-row-reverse' : ''}`}
          >
            {message.sender === 'character' && (
              <div className="w-10 h-10 rounded-full overflow-hidden border-2 border-gray-200 flex-shrink-0">
                <ImageWithFallback
                  src={character.avatar}
                  alt={character.name}
                  className="w-full h-full object-cover"
                />
              </div>
            )}
            
            <div className={`flex flex-col ${message.sender === 'user' ? 'items-end' : 'items-start'} max-w-[75%]`}>
              <div
                className={`rounded-2xl px-4 py-3 ${
                  message.sender === 'user'
                    ? 'bg-primary text-white'
                    : 'bg-gray-100 text-gray-900'
                }`}
              >
                <p className="text-sm">{message.text}</p>
              </div>
              
              {message.likabilityChange !== undefined && message.likabilityChange !== 0 && (
                <div className={`flex items-center gap-1 mt-1 text-xs ${
                  message.likabilityChange > 0 ? 'text-green-600' : 'text-red-600'
                }`}>
                  {message.likabilityChange > 0 ? (
                    <TrendingUp size={12} />
                  ) : (
                    <TrendingDown size={12} />
                  )}
                  <span>
                    {message.likabilityChange > 0 ? '+' : ''}{message.likabilityChange}
                  </span>
                </div>
              )}
              
              <span className="text-xs text-gray-500 mt-1">
                {message.timestamp.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}
              </span>
            </div>

            {message.sender === 'user' && (
              <div className="w-10 h-10 rounded-full bg-gradient-to-br from-blue-500 to-cyan-500 flex items-center justify-center text-white flex-shrink-0">
                <span>나</span>
              </div>
            )}
          </div>
        ))}
        <div ref={messagesEndRef} />
      </div>

      {/* Input Area */}
      {error && <div className="mx-6 mb-2 rounded-xl bg-red-50 p-3 text-sm text-red-700" role="alert">{error}</div>}
      <div className="p-4 bg-white border-t border-gray-200">
        <div className="flex gap-2">
          <Input
            type="text"
            placeholder={`${character.name}에게 영어로 메시지 보내기...`}
            value={inputText}
            onChange={(e) => setInputText(e.target.value)}
            onKeyPress={handleKeyPress}
            className="flex-1 h-12 rounded-xl bg-gray-50 border-gray-200"
          />
          <Button
            onClick={handleSend}
            disabled={!inputText.trim()}
            className="h-12 w-12 rounded-xl bg-primary hover:bg-primary/90 flex-shrink-0 p-0"
          >
            <Send size={20} />
          </Button>
        </div>
        
        <div className="mt-3 flex justify-center">
          <p className="text-xs text-gray-500 text-center max-w-md">
            {isSelfMode 
              ? "💡 업무 아이디어를 여러 방식으로 표현해 보세요. AI가 자연스러운 영어로 다듬어 줍니다."
              : "💡 상황과 상대의 성격에 맞는 표현을 사용하세요. 빈 칭찬보다 적절한 공감·전문성·경계 존중이 중요합니다."
            }
          </p>
        </div>
      </div>
    </div>
  );
}
