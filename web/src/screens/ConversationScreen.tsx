import React, { useState, useEffect } from 'react';
import { Button } from '../components/ui/button';
import { Progress } from '../components/ui/progress';
import { ArrowLeft, Volume2, VolumeX, Lightbulb, Settings2, SkipForward, Play, Pause, ChevronDown, Mic, Type, MessageSquare, Send, X } from 'lucide-react';
import { ImageWithFallback } from '../components/figma/ImageWithFallback';
import { apiClient } from '../lib/api';
import type { PersonalizedScenario, CharacterInteractionRequest, AdvancedFeedbackRequest } from '../lib/api';
import { estimateLikabilityDelta, getCharacterLikability, saveCharacterLikability } from '../lib/likability-store';
import { scenarioBackground } from '../lib/visual-assets';
import { characterPortrait } from '../lib/visual-assets';
import { speechController } from '../lib/speech-toggle';
import { speakText, stopSpeaking } from '../lib/text-to-speech';

interface ConversationScreenProps {
  onBack: () => void;
  onComplete: (result: {
    likability: number;
    score: number;
    foundHiddenChoice: boolean;
    session?: { id?: number; sessionId?: string; title?: string; totalScore?: number; averageScore?: number; playTime?: number; interactions?: number; characterStates?: Record<string, any> };
  }) => void;
  mode?: 'instant' | 'fixed' | 'game';
  currentStage?: number;
  totalStages?: number;
  scenario?: PersonalizedScenario | null;
  sessionId?: string | null;
}

interface DialogueLine {
  id: number;
  type: 'scene' | 'character' | 'narration' | 'user' | 'action';
  character?: string;
  characterPosition?: 'left' | 'center' | 'right';
  text: string;
  emotion?: string;
  isAction?: boolean; // For bracketed actions
}



export function ConversationScreen({ 
  onBack, 
  onComplete, 
  mode = 'instant', 
  currentStage = 1, 
  totalStages = 5,
  scenario = null,
  sessionId = null
}: ConversationScreenProps) {
  const storedSettings = (() => { try { return JSON.parse(localStorage.getItem('biztalk_settings') || '{}'); } catch { return {}; } })();
  // API와 시나리오 상태
  const [apiScenario, setApiScenario] = useState<PersonalizedScenario | null>(scenario);
  const [activeSessionId, setActiveSessionId] = useState<string | null>(sessionId);
  const [conversationHistory, setConversationHistory] = useState<Array<{role: string, content: string}>>([]);
  const [currentStageNumber, setCurrentStageNumber] = useState(0);
  const [currentCharacter, setCurrentCharacter] = useState<any>(null);
  const [isLoadingResponse, setIsLoadingResponse] = useState(false);

  // UI 상태
  const [currentDialogueIndex, setCurrentDialogueIndex] = useState(0);
  const [likability, setLikability] = useState(75);
  const [showChoices, setShowChoices] = useState(false);
  const [userChoice, setUserChoice] = useState<string | null>(null);
  const [isAutoPlaying, setIsAutoPlaying] = useState(false);
  const [hasHiddenChoice, setHasHiddenChoice] = useState(true);
  const [isMuted, setIsMuted] = useState(!(storedSettings.ttsEnabled ?? true));
  const [displayedText, setDisplayedText] = useState('');
  const [isTyping, setIsTyping] = useState(false);
  const [inputMode, setInputMode] = useState<'choice' | 'text' | 'voice'>(storedSettings.userInput || 'choice');
  const [textInput, setTextInput] = useState('');
  const [showSubtitles, setShowSubtitles] = useState(storedSettings.subtitles ?? true);
  const [showSettingsDialog, setShowSettingsDialog] = useState(false);
  const [showHint, setShowHint] = useState(false);
  const [characterOutput, setCharacterOutput] = useState<'text' | 'voice'>(storedSettings.characterOutput || 'text');
  const [userInputMethod, setUserInputMethod] = useState<'choice' | 'text' | 'voice'>(storedSettings.userInput || 'choice');
  const sttEnabled = storedSettings.sttEnabled ?? true;
  const ttsEnabled = storedSettings.ttsEnabled ?? true;
  const [showSceneIntro, setShowSceneIntro] = useState(true);
  const [hasUsedKeyPhrase, setHasUsedKeyPhrase] = useState(false);
  const [achievedConditions, setAchievedConditions] = useState<string[]>([]);
  const [isRecording, setIsRecording] = useState(false);
  const [currentScore, setCurrentScore] = useState(0);
  const [foundHiddenChoice, setFoundHiddenChoice] = useState(false);
  const [responseError, setResponseError] = useState('');

  const finishConversation = (session?: { id?: number; sessionId?: string; title?: string; totalScore?: number; averageScore?: number; playTime?: number; interactions?: number; characterStates?: Record<string, any> }) =>
    onComplete({ likability, score: session?.averageScore ?? session?.totalScore ?? currentScore, foundHiddenChoice, session });

  type ChoiceOption = { id: string | number; text: string; isHidden: boolean; unlockCondition?: string; conditionDescription?: string };
  const currentStageData = apiScenario?.stages?.[currentStageNumber];
  const choices: ChoiceOption[] = (currentStageData?.choices || []).map((choice: any, index: number) =>
    typeof choice === 'string'
      ? { id: `${currentStageData.id}_${index}`, text: choice, isHidden: false }
      : {
          id: choice.id ?? `${currentStageData.id}_${index}`,
          text: String(choice.text ?? choice.label ?? ''),
          isHidden: Boolean(choice.isHidden),
          unlockCondition: choice.unlockCondition,
          conditionDescription: choice.conditionDescription,
        }
  ).filter(choice => choice.text.trim().length > 0);

  // Check if a choice is unlocked based on conditions
  const isChoiceUnlocked = (choice: typeof choices[0]) => {
    if (!choice.isHidden) return true;
    
    switch (choice.unlockCondition) {
      case 'high_likability':
        return likability > 70;
      case 'key_phrase':
        return hasUsedKeyPhrase;
      default:
        return achievedConditions.includes(choice.unlockCondition || '');
    }
  };

  // Filter choices based on conditions (for hidden responses)
  const availableChoices = choices.filter(choice => isChoiceUnlocked(choice));

  const stageCharacter = apiScenario?.characters?.find(character => character.id === currentStageData?.characterId);
  const currentDialogue: DialogueLine = apiScenario && currentStageData
    ? {
        id: currentStageNumber + 1,
        type: 'character',
        character: stageCharacter?.name || 'AI 캐릭터',
        characterPosition: 'right',
        text: currentStageData.message,
      }
    : { id: 0, type: 'narration', text: '시나리오 데이터를 불러오지 못했습니다.' };
  const isCharacterSpeaking = currentDialogue.type === 'character';
  const backgroundImage = scenarioBackground(apiScenario?.title, apiScenario?.description, currentStageData?.message);

  // Typing animation effect
  useEffect(() => {
    const dialogueText = currentDialogue.text;
    const dialogueType = currentDialogue.type;

    if (dialogueType === 'character' && showSubtitles) {
      setIsTyping(true);
      setDisplayedText('');
      let index = 0;
      const fullText = dialogueText;
      
      const timer = setInterval(() => {
        if (index < fullText.length) {
          setDisplayedText(fullText.substring(0, index + 1));
          index++;
        } else {
          setIsTyping(false);
          clearInterval(timer);
        }
      }, 30);

      return () => clearInterval(timer);
    } else {
      setDisplayedText(dialogueText);
      setIsTyping(false);
    }
  }, [currentStageNumber, currentDialogueIndex, currentDialogue.text, currentDialogue.type, showSubtitles]);

  useEffect(() => {
    if (!isCharacterSpeaking || characterOutput !== 'voice' || !ttsEnabled || isMuted) {
      void stopSpeaking();
      return;
    }
    void speakText(currentDialogue.text, 'en-US').catch((error) =>
      setResponseError(error instanceof Error ? error.message : '음성 재생에 실패했습니다.')
    );
    return () => { void stopSpeaking(); };
  }, [currentStageNumber, currentDialogue.text, isCharacterSpeaking, characterOutput, ttsEnabled, isMuted]);

  useEffect(() => {
    const current = (() => { try { return JSON.parse(localStorage.getItem('biztalk_settings') || '{}'); } catch { return {}; } })();
    localStorage.setItem('biztalk_settings', JSON.stringify({ ...current, characterOutput, userInput: userInputMethod, subtitles: showSubtitles }));
  }, [characterOutput, userInputMethod, showSubtitles]);

  // 대사를 모두 읽으면 별도의 '다음' 조작 없이 응답 수단을 연다.
  // 화면 높이가 작은 환경에서 하단 버튼이 가려져 진행이 막히는 문제도 함께 방지한다.
  useEffect(() => {
    if (isTyping || showChoices || userChoice || isLoadingResponse) return;
    if (!apiScenario || !currentStageData) return;

    const timer = window.setTimeout(() => setShowChoices(true), 350);
    return () => window.clearTimeout(timer);
  }, [isTyping, showChoices, userChoice, isLoadingResponse, apiScenario, currentStageData]);

  // AI가 특정 단계에 선택지를 만들지 않은 경우에도 진행이 막히지 않게 한다.
  useEffect(() => {
    if (showChoices && choices.length === 0) setInputMode('text');
  }, [showChoices, currentStageNumber, choices.length]);

  // Auto-advance effect
  useEffect(() => {
    if (isAutoPlaying && !isTyping && !showChoices && isCharacterSpeaking) {
      const timer = setTimeout(() => {
        handleNext();
      }, 2500);
      return () => clearTimeout(timer);
    }
  }, [isAutoPlaying, isTyping, showChoices, isCharacterSpeaking]);

  // ESC key handler for dialogs
  useEffect(() => {
    const handleEscKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        if (showSettingsDialog) {
          setShowSettingsDialog(false);
        } else if (showHint) {
          setShowHint(false);
        }
      }
    };

    window.addEventListener('keydown', handleEscKey);
    return () => window.removeEventListener('keydown', handleEscKey);
  }, [showSettingsDialog, showHint]);

  const handleNext = () => {
    if (isTyping) {
      setDisplayedText(currentDialogue.text);
      setIsTyping(false);
      return;
    }

    setShowChoices(true);
    setUserChoice(null);
  };

  // API 통합: 시나리오 초기화
  useEffect(() => {
    if (apiScenario && apiScenario.stages && apiScenario.stages.length > 0) {
      const resumeIndex = mode === 'game'
        ? Math.max(0, Math.min(apiScenario.stages.length - 1, currentStage - 1))
        : 0;
      const firstStage = apiScenario.stages[resumeIndex];
      const char = apiScenario.characters?.find(c => c.id === firstStage.characterId);
      setCurrentCharacter(char);
      setCurrentStageNumber(resumeIndex);
      setLikability(getCharacterLikability(String(char?.id || 'scenario-character'), char?.initialLikability || 75));
      
      // 첫 메시지 설정
      setDisplayedText(firstStage.message || '');
      setConversationHistory([
        { role: 'system', content: `You are ${char?.name}, ${char?.role}. ${char?.personality}` },
        { role: 'assistant', content: firstStage.message || '' }
      ]);
      setShowChoices(false);
      setUserChoice(null);
    }
  }, [apiScenario, currentStage, mode]);

  // API 통합: 사용자 응답 처리 및 AI 피드백 요청
  const handleApiUserResponse = async (userResponse: string, method: 'choice' | 'text' | 'voice' = 'choice') => {
    if (!apiScenario || !activeSessionId || !currentCharacter) {
      console.warn('⚠️ 시나리오, 세션 ID, 또는 캐릭터 정보가 없습니다.');
      return;
    }

    setIsLoadingResponse(true);
    setResponseError('');
    const characterKey = String(currentCharacter.id || currentCharacter.name || 'scenario-character');
    const delta = estimateLikabilityDelta(userResponse);

    try {
      const stage = apiScenario.stages?.[currentStageNumber];
      if (!stage) throw new Error('현재 스테이지 정보를 찾을 수 없습니다.');
      const stageId = String((stage as any).id ?? (stage as any).stageId ?? `stage_${currentStageNumber + 1}`);
      const characterMessage = String((stage as any).message ?? displayedText ?? '');
      const startedAt = Date.now();
      const proceedResult = await apiClient.processStageInteraction(activeSessionId, {
        stageId,
        stageNumber: currentStageNumber + 1,
        characterMessage,
        userResponse,
        inputMethod: method,
        interactionTime: Math.max(1, Math.round((Date.now() - startedAt) / 1000)),
        conversationHistory,
      });
      
      if (proceedResult.success && proceedResult.data?.success !== false) {
        const feedback = proceedResult.data?.feedback || {};
        const sessionState = proceedResult.data?.session || {};
        const nextScore = Number(sessionState.totalScore ?? currentScore + Number(feedback.overallScore || 0));
        setCurrentScore(nextScore);
        const serverLikability = Number(feedback.characterReactions?.likability);
        setLikability(prev => saveCharacterLikability(characterKey, Number.isFinite(serverLikability) ? serverLikability : prev + delta));

        const characterResponse = String(feedback.characterReactions?.feedback || '');
        
        // 대화 히스토리 업데이트
        setConversationHistory(prev => [
          ...prev,
          { role: 'user', content: userResponse },
          ...(characterResponse ? [{ role: 'assistant', content: characterResponse }] : [])
        ]);
        
        // 다음 스테이지로 이동 또는 선택지 표시
        if (currentStageNumber < (apiScenario.stages?.length || 0) - 1) {
          const nextStageNumber = currentStageNumber + 1;
          const nextStage = apiScenario.stages[nextStageNumber];
          const nextCharacter = apiScenario.characters?.find(character => character.id === nextStage.characterId);
          setCurrentStageNumber(nextStageNumber);
          setCurrentCharacter(nextCharacter);
          setDisplayedText(nextStage.message);
          setUserChoice(null);
          setShowChoices(false);
        } else {
          const completed = await apiClient.completeScenarioSession(activeSessionId);
          if (!completed.success || completed.data?.success === false) {
            throw new Error(completed.error || '세션 완료 저장에 실패했습니다.');
          }
          finishConversation(completed.data?.session);
        }
      } else {
        throw new Error(proceedResult.error || '스테이지 진행 응답이 올바르지 않습니다.');
      }
    } catch (error) {
      console.error('❌ API 응답 처리 실패:', error);
      setUserChoice(null);
      setShowChoices(true);
      setResponseError(error instanceof Error ? error.message : '응답 저장 중 오류가 발생했습니다. 다시 시도해 주세요.');
    } finally {
      setIsLoadingResponse(false);
    }
  };

  // 선택지 클릭 시 API 호출
  const handleApiChoiceSelect = async (choice: typeof choices[0]) => {
    if (isLoadingResponse) return;
    if (choice.isHidden) setFoundHiddenChoice(true);
    setUserChoice(choice.text);
    setShowChoices(false);
    
    await handleApiUserResponse(choice.text, 'choice');
  };

  // 텍스트 입력 제출 시 API 호출
  const handleApiTextSubmit = async () => {
    if (textInput.trim()) {
      setUserChoice(textInput);
      const text = textInput;
      setTextInput('');
      
      await handleApiUserResponse(text, 'text');
    }
  };

  // 음성 입력 완료 시 API 호출
  const handleApiVoiceInput = async (voiceText: string) => {
    if (voiceText.trim()) {
      setUserChoice(voiceText);
      
      await handleApiUserResponse(voiceText, 'voice');
    }
  };

  const toggleVoiceInput = async () => {
    if (isLoadingResponse) return;
    if (!sttEnabled) {
      setResponseError('설정에서 음성 입력(STT)을 켜 주세요.');
      return;
    }
    if (isRecording) {
      await speechController.stop();
      setIsRecording(false);
      return;
    }

    setResponseError('');
    setIsRecording(true);
    try {
      await speechController.start(
        (recognizedText) => {
          setIsRecording(false);
          void handleApiVoiceInput(recognizedText);
        },
        'en-US'
      );
    } catch (error) {
      setIsRecording(false);
      setResponseError(error instanceof Error ? error.message : '음성 인식을 시작하지 못했습니다.');
    }
  };

  return (
    <div className="h-full w-full relative overflow-hidden bg-black">
      {responseError && <div className="absolute top-16 left-1/2 -translate-x-1/2 z-50 max-w-[90%] rounded-xl bg-red-600/95 px-4 py-3 text-sm text-white shadow-xl" role="alert">{responseError}</div>}
      {/* Background Image with Overlay */}
      <div className="absolute inset-0">
        <ImageWithFallback
          src={backgroundImage}
          alt="현재 시나리오 배경"
          className="w-full h-full object-cover"
        />
        <div className="absolute inset-0 bg-gradient-to-b from-black/30 via-black/20 to-black/60" />
      </div>

      {/* Scene Introduction - Center (appears then fades) */}
      {currentDialogue.type === 'scene' && showSceneIntro && (
        <div className="absolute inset-0 z-50 flex items-center justify-center pointer-events-none animate-in fade-in zoom-in-95 duration-700">
          <div className="bg-black/90 backdrop-blur-xl rounded-2xl px-8 py-6 border-2 border-white/20 shadow-2xl max-w-lg mx-8 animate-out fade-out zoom-out-95 duration-500" style={{ animationDelay: '2.5s' }}>
            <p className="text-white text-center text-lg">{currentDialogue.text}</p>
          </div>
        </div>
      )}



      {/* Game Mode - Stage Indicator (Top Center) */}
      {mode === 'game' && (
        <div className="absolute top-4 left-1/2 -translate-x-1/2 z-30 animate-in fade-in slide-in-from-top-2">
          <div className="bg-gradient-to-r from-purple-600 to-pink-600 backdrop-blur-md rounded-full px-6 py-2 border border-white/20 shadow-lg">
            <div className="flex items-center gap-3">
              <span className="text-white text-sm">단계 {currentStageNumber + 1}/{apiScenario?.stages?.length || totalStages}</span>
              <div className="flex gap-1">
                {[...Array(totalStages)].map((_, i) => (
                  <div
                    key={i}
                    className={`w-1.5 h-1.5 rounded-full transition-all ${
                      i <= currentStageNumber ? 'bg-white' : 'bg-white/30'
                    }`}
                  />
                ))}
              </div>
            </div>
          </div>
        </div>
      )}

      {/* Top Right Controls */}
      <div className="absolute top-4 right-4 z-30 flex items-center gap-2">
        {/* Likability */}
        <div className="flex items-center gap-2 bg-black/70 backdrop-blur-md rounded-lg px-3 py-1.5 border border-white/10">
          <span className="text-white text-xs">호감도</span>
          <div className="w-20">
            <Progress 
              value={likability} 
              className="h-1.5"
              style={{
                //@ts-ignore
                '--progress-background': likability > 60 ? '#00B5AD' : likability > 30 ? '#F59E0B' : '#EF4444'
              }}
            />
          </div>
          <span className="text-white text-xs">{likability}</span>
        </div>

        {/* Control Buttons */}
        <button 
          onClick={() => {
            const nextMuted = !isMuted;
            setIsMuted(nextMuted);
            if (nextMuted) void stopSpeaking();
          }}
          className={`p-2 backdrop-blur-md rounded-lg hover:bg-black/80 transition-colors border border-white/10 ${
            isMuted ? 'bg-black/70' : 'bg-accent/80'
          }`}
          title={isMuted ? "음소거" : "음성 ON"}
        >
          {isMuted ? <VolumeX size={14} className="text-white" /> : <Volume2 size={14} className="text-white" />}
        </button>
        
        <button 
          onClick={() => setIsAutoPlaying(!isAutoPlaying)}
          className={`p-2 backdrop-blur-md rounded-lg hover:bg-black/80 transition-colors border border-white/10 ${
            isAutoPlaying ? 'bg-accent/80' : 'bg-black/70'
          }`}
          title={isAutoPlaying ? "자동 재생 중" : "자동 재생"}
        >
          {isAutoPlaying ? <Pause size={14} className="text-white" /> : <Play size={14} className="text-white" />}
        </button>

        <button 
          onClick={() => setShowSubtitles(!showSubtitles)}
          className={`p-2 backdrop-blur-md rounded-lg transition-colors border ${
            showSubtitles 
              ? 'bg-accent border-accent/50 hover:bg-accent/90' 
              : 'bg-black/70 border-white/10 hover:bg-black/80'
          }`}
          title={showSubtitles ? "자막 ON" : "자막 OFF"}
        >
          <MessageSquare size={14} className="text-white" />
        </button>

        <button 
          onClick={() => setShowHint(!showHint)}
          className={`p-2 backdrop-blur-md rounded-lg transition-colors border ${
            showHint 
              ? 'bg-yellow-500 border-yellow-400/50 hover:bg-yellow-500/90' 
              : 'bg-black/70 border-white/10 hover:bg-black/80'
          }`}
          title="힌트"
        >
          <Lightbulb size={14} className="text-white" />
        </button>

        <button 
          onClick={() => setShowSettingsDialog(!showSettingsDialog)}
          className={`p-2 backdrop-blur-md rounded-lg transition-colors border ${
            showSettingsDialog 
              ? 'bg-primary border-primary/50 hover:bg-primary/90' 
              : 'bg-black/70 border-white/10 hover:bg-black/80'
          }`}
          title="설정"
        >
          <Settings2 size={14} className="text-white" />
        </button>

        <button 
          onClick={onBack}
          className="p-2 bg-black/70 backdrop-blur-md rounded-lg hover:bg-black/80 transition-colors border border-white/10"
          title="뒤로가기"
        >
          <ArrowLeft size={14} className="text-white" />
        </button>
      </div>

      {/* Character Display */}
      {isCharacterSpeaking && !showChoices && (
        <div className="absolute right-0 bottom-0 h-4/5 w-2/5 z-15 pointer-events-none">
          <div className="relative w-full h-full animate-in fade-in slide-in-from-right-4 duration-500">
            {/* Character Illustration */}
            <ImageWithFallback
              src={characterPortrait(currentCharacter?.name, currentCharacter?.avatarUrl)}
              alt={currentCharacter?.name || '시나리오 캐릭터'}
              className="absolute bottom-0 right-0 h-full w-full object-contain object-bottom drop-shadow-2xl"
            />
          </div>
        </div>
      )}

      {/* User's Previous Choice Display */}
      {userChoice && (
        <div className="absolute left-1/2 top-1/2 -translate-x-1/2 -translate-y-1/2 z-20 max-w-lg w-full px-8 animate-in fade-in zoom-in-95 duration-300">
          <div className="bg-primary/95 backdrop-blur-md rounded-xl px-6 py-4 border-2 border-blue-400/50 shadow-2xl">
            <p className="text-white text-center">{userChoice}</p>
          </div>
        </div>
      )}

      {/* Choice/Input Area - Bottom */}
      {showChoices && !userChoice && (
        <div className="absolute bottom-0 left-0 right-0 z-30 pb-3 px-4">
          <div className="bg-black/95 backdrop-blur-xl rounded-2xl border border-white/10 shadow-2xl p-3 max-h-[40vh] overflow-y-auto">
            <div className="mb-3 rounded-xl border border-white/10 bg-white/5 px-4 py-3">
              <p className="mb-1 text-xs font-medium text-purple-300">{currentDialogue.character}</p>
              <p className="text-sm leading-relaxed text-white">{currentDialogue.text}</p>
            </div>
            {/* Choice Mode - Show choice buttons */}
            {inputMode === 'choice' && (
              <div className="space-y-2">
                {(availableChoices.length > 0 ? availableChoices : choices).map((choice, index) => {
                  const isAction = choice.text.startsWith('(') && choice.text.includes(')');
                  const isHiddenChoice = choice.isHidden;
                  
                  return (
                    <button
                      key={choice.id}
                      onClick={() => handleApiChoiceSelect(choice)}
                      disabled={isLoadingResponse}
                      className={`w-full text-left p-3 rounded-lg backdrop-blur-md hover:scale-[1.01] transition-all group animate-in fade-in slide-in-from-bottom-2 ${
                        isLoadingResponse ? 'opacity-50 cursor-not-allowed' : ''
                      } ${
                        isHiddenChoice
                          ? 'bg-gradient-to-r from-purple-900/80 to-pink-900/80 border border-purple-400/40 hover:border-purple-300/60'
                          : 'bg-white/5 border border-white/10 hover:bg-white/10 hover:border-accent/50'
                      }`}
                      style={{ animationDelay: `${index * 50}ms` }}
                    >
                      <div className="flex items-start gap-2.5">
                        {isHiddenChoice && (
                          <div className="flex-shrink-0 flex flex-col items-center gap-0.5 mt-0.5">
                            <span className="text-yellow-400 text-xs">🔓</span>
                            <span className="text-[8px] text-purple-300 text-center leading-tight max-w-[50px]">{choice.conditionDescription}</span>
                          </div>
                        )}
                        <p className={`text-sm leading-snug flex-1 ${
                          isAction ? 'text-yellow-300 italic' : 'text-white'
                        }`}>
                          {choice.text}
                        </p>
                      </div>
                    </button>
                  );
                })}
              </div>
            )}

            {/* Text Mode - Show text input */}
            {inputMode === 'text' && (
              <div className="flex items-center gap-3 animate-in fade-in zoom-in-95">
                <input
                  type="text"
                  value={textInput}
                  onChange={(e) => setTextInput(e.target.value)}
                  onKeyDown={(e) => e.key === 'Enter' && handleApiTextSubmit()}
                  placeholder={choices.length === 0 ? '이 상황에 영어로 답변해 보세요' : '영어로 답변을 입력하세요'}
                  className="flex-1 bg-white/10 border border-white/20 rounded-lg px-4 py-3 text-white placeholder:text-white/40 focus:outline-none focus:border-accent focus:bg-white/15 transition-all"
                  autoFocus
                  disabled={isLoadingResponse}
                />
                <button
                  onClick={handleApiTextSubmit}
                  disabled={!textInput.trim() || isLoadingResponse}
                  className="bg-accent hover:bg-accent/90 disabled:bg-white/10 disabled:text-white/40 text-white p-3 rounded-lg transition-all disabled:cursor-not-allowed"
                >
                  <Send size={20} />
                </button>
              </div>
            )}

            {/* Voice Mode - Show voice recording UI */}
            {inputMode === 'voice' && (
              <div className="flex flex-col items-center gap-4 py-6 animate-in fade-in zoom-in-95">
                {!isRecording ? (
                  <>
                    <div className="relative">
                      <button
                        className="bg-accent hover:bg-accent/90 text-white p-6 rounded-full transition-all"
                        onClick={() => void toggleVoiceInput()}
                      >
                        <Mic size={32} />
                      </button>
                    </div>
                    <p className="text-white/70 text-sm">마이크를 눌러 시작하세요</p>
                  </>
                ) : (
                  <>
                    <div className="relative">
                      <button
                        className="bg-destructive hover:bg-destructive/90 text-white p-6 rounded-full transition-all animate-pulse"
                        onClick={() => void toggleVoiceInput()}
                      >
                        <Mic size={32} />
                      </button>
                      <div className="absolute inset-0 rounded-full bg-destructive/30 animate-ping" />
                    </div>
                    <p className="text-destructive text-sm animate-pulse">● 녹음 중...</p>
                    <p className="text-white/50 text-xs">다시 누르면 녹음을 종료합니다</p>
                    <button
                      onClick={() => void toggleVoiceInput()}
                      className="text-white/60 hover:text-white text-xs flex items-center gap-1.5 mt-2"
                    >
                      <X size={14} />
                      취소
                    </button>
                  </>
                )}
              </div>
            )}
          </div>
        </div>
      )}

      {/* Bottom Dialogue Box */}
      {!showChoices && showSubtitles && (
        <div className="absolute bottom-0 left-0 right-0 z-20">
          {/* Dialogue Text Box */}
          {isCharacterSpeaking && (
            <div className="mx-6 mb-4">
              <div className="bg-black/85 backdrop-blur-xl rounded-2xl border border-white/10 shadow-2xl overflow-hidden">
                {/* Name Plate */}
                <div className="px-6 pt-4 pb-2">
                  <div className="inline-block bg-gradient-to-r from-purple-600 to-pink-600 px-4 py-1.5 rounded-full">
                    <span className="text-white text-sm">{currentDialogue.character}</span>
                  </div>
                </div>

                {/* Dialogue Text */}
                <div className="px-6 pb-5 pt-2">
                  <p className="text-white leading-relaxed min-h-[60px]">
                    {displayedText}
                  </p>
                </div>

                {/* Next Indicator */}
                {!isTyping && (
                  <div className="absolute bottom-4 right-6 animate-bounce">
                    <ChevronDown size={20} className="text-white/70" />
                  </div>
                )}
              </div>
            </div>
          )}

          {/* Input Controls Bar */}
          <div className="bg-black/90 backdrop-blur-xl border-t border-white/10 px-6 py-3">
            <div className="flex items-center justify-between gap-4">
              {/* Input Mode Toggle */}
              <div className="flex items-center gap-2 bg-white/5 rounded-lg p-1 border border-white/10">
                <button
                  onClick={() => {
                    if (!isRecording) {
                      setInputMode('choice');
                    }
                  }}
                  disabled={isRecording}
                  className={`px-3 py-1.5 rounded text-xs transition-all flex items-center gap-1.5 ${
                    inputMode === 'choice' ? 'bg-accent text-white' : 'text-white/60 hover:text-white'
                  } ${isRecording ? 'opacity-50 cursor-not-allowed' : ''}`}
                >
                  <MessageSquare size={14} />
                  <span>선택지</span>
                </button>
                <button
                  onClick={() => {
                    if (!isRecording) {
                      setInputMode('text');
                    }
                  }}
                  disabled={isRecording}
                  className={`px-3 py-1.5 rounded text-xs transition-all flex items-center gap-1.5 ${
                    inputMode === 'text' ? 'bg-accent text-white' : 'text-white/60 hover:text-white'
                  } ${isRecording ? 'opacity-50 cursor-not-allowed' : ''}`}
                >
                  <Type size={14} />
                  <span>직접 입력</span>
                </button>
                <button
                  onClick={() => {
                    if (!isRecording) {
                      setInputMode('voice');
                    }
                  }}
                  disabled={isRecording || !sttEnabled}
                  className={`px-3 py-1.5 rounded text-xs transition-all flex items-center gap-1.5 ${
                    inputMode === 'voice' ? 'bg-accent text-white' : 'text-white/60 hover:text-white'
                  } ${isRecording || !sttEnabled ? 'opacity-50 cursor-not-allowed' : ''}`}
                  title={sttEnabled ? '음성으로 답변' : '설정에서 STT를 켜 주세요'}
                >
                  <Mic size={14} />
                  <span>음성</span>
                </button>
              </div>

              {/* Mode indicator text */}
              <div className="flex-1 text-right">
                {showChoices && (
                  <p className={`text-xs ${isRecording ? 'text-destructive animate-pulse' : 'text-white/50'}`}>
                    {inputMode === 'choice' && '답변을 선택하세요'}
                    {inputMode === 'text' && '영어로 답변을 입력하세요'}
                    {inputMode === 'voice' && !isRecording && '마이크를 눌러 말하세요'}
                    {inputMode === 'voice' && isRecording && '● 음성 인식 중...'}
                  </p>
                )}
              </div>

              {/* Next Button (when not in input mode or not showing choices) */}
              {(!showChoices || inputMode === 'choice') && (
                <Button
                  onClick={handleNext}
                  className="bg-white/10 hover:bg-white/20 text-white px-5 py-2 rounded-lg border border-white/20 flex items-center gap-2 h-auto ml-auto"
                >
                  <span className="text-sm">다음</span>
                  <SkipForward size={14} />
                </Button>
              )}
            </div>
          </div>
        </div>
      )}

      {/* Click anywhere to continue (when not showing choices) */}
      {!showChoices && !userChoice && !showSettingsDialog && !showHint && (
        <div 
          onClick={handleNext}
          className="absolute inset-0 z-5 cursor-pointer"
          title="계속하려면 클릭하세요"
        />
      )}

      {/* Hint Display */}
      {showHint && (
        <div className="absolute top-20 right-4 z-40 max-w-xs animate-in fade-in slide-in-from-right-2">
          <div className="bg-yellow-500 backdrop-blur-md rounded-xl p-4 border-2 border-yellow-400 shadow-2xl">
            <div className="flex items-start gap-3">
              <Lightbulb size={20} className="text-white flex-shrink-0 mt-0.5" />
              <div>
                <h4 className="text-white mb-2">💡 도움말</h4>
                <p className="text-sm text-white/90 leading-relaxed">
                  Consider the professional context and James's role as a Product Manager. 
                  He values realistic assessments and clear communication.
                </p>
              </div>
              <button 
                onClick={() => setShowHint(false)}
                className="text-white/80 hover:text-white flex-shrink-0"
              >
                <X size={18} />
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Settings Dialog */}
      {showSettingsDialog && (
        <div 
          className="absolute inset-0 z-50 flex items-center justify-center bg-black/70 backdrop-blur-sm p-4"
          onClick={() => setShowSettingsDialog(false)}
        >
          <div 
            className="bg-white rounded-2xl shadow-2xl max-w-md w-full max-h-[90vh] overflow-y-auto flex flex-col"
            onClick={(e) => e.stopPropagation()}
          >
            {/* Header - Fixed */}
            <div className="px-5 pt-4 pb-3 border-b border-gray-200 flex-shrink-0">
              <div className="flex items-center justify-between">
                <h3 className="text-gray-900">대화 설정</h3>
                <button
                  onClick={() => setShowSettingsDialog(false)}
                  className="p-2 hover:bg-gray-100 rounded-lg transition-colors"
                >
                  <X size={20} />
                </button>
              </div>
              <p className="text-sm text-gray-600 mt-1">대화 방식을 설정하세요</p>
            </div>

            {/* Content - Scrollable */}
            <div className="px-5 py-4 space-y-5 overflow-y-auto flex-1">
              {/* Character Output */}
              <div>
                <label className="text-sm mb-2 block text-gray-900">캐릭터 응답 방식</label>
                <div className="grid grid-cols-2 gap-2">
                  <button
                    onClick={() => setCharacterOutput('text')}
                    className={`p-3 rounded-xl border-2 transition-all ${
                      characterOutput === 'text'
                        ? 'border-primary bg-blue-50'
                        : 'border-gray-200'
                    }`}
                  >
                    <MessageSquare size={20} className={`mx-auto mb-1 ${characterOutput === 'text' ? 'text-primary' : 'text-gray-400'}`} />
                    <p className="text-sm text-gray-900">텍스트</p>
                    <p className="text-xs text-gray-500 mt-0.5">응답을 화면으로 읽어요</p>
                  </button>
                  <button
                    onClick={() => setCharacterOutput('voice')}
                    className={`p-3 rounded-xl border-2 transition-all ${
                      characterOutput === 'voice'
                        ? 'border-primary bg-blue-50'
                        : 'border-gray-200'
                    }`}
                  >
                    <Volume2 size={20} className={`mx-auto mb-1 ${characterOutput === 'voice' ? 'text-primary' : 'text-gray-400'}`} />
                    <p className="text-sm text-gray-900">음성 듣기(TTS)</p>
                    <p className="text-xs text-gray-500 mt-0.5">캐릭터 응답을 들어요</p>
                  </button>
                </div>
              </div>

              {/* User Input Method */}
              <div>
                <label className="text-sm mb-2 block text-gray-900">내 응답 방식</label>
                <div className="grid grid-cols-3 gap-2">
                  <button
                    onClick={() => {
                      setUserInputMethod('choice');
                      setInputMode('choice');
                    }}
                    className={`p-2.5 rounded-xl border-2 transition-all ${
                      userInputMethod === 'choice'
                        ? 'border-primary bg-blue-50 text-primary'
                        : 'border-gray-200 text-gray-700'
                    }`}
                  >
                    <p className="text-xs">선택지</p>
                  </button>
                  <button
                    onClick={() => {
                      setUserInputMethod('text');
                      setInputMode('text');
                    }}
                    className={`p-2.5 rounded-xl border-2 transition-all ${
                      userInputMethod === 'text'
                        ? 'border-primary bg-blue-50 text-primary'
                        : 'border-gray-200 text-gray-700'
                    }`}
                  >
                    <p className="text-xs">직접 입력</p>
                  </button>
                  <button
                    onClick={() => {
                      setUserInputMethod('voice');
                      setInputMode('voice');
                    }}
                    className={`p-2.5 rounded-xl border-2 transition-all ${
                      userInputMethod === 'voice'
                        ? 'border-primary bg-blue-50 text-primary'
                        : 'border-gray-200 text-gray-700'
                    }`}
                  >
                    <p className="text-xs">음성 입력(STT)</p>
                  </button>
                </div>
              </div>

              {/* Additional Settings */}
              <div className="pt-3 border-t border-gray-200">
                <div className="flex items-center justify-between mb-2.5">
                  <span className="text-sm text-gray-900">자막</span>
                  <button
                    onClick={() => setShowSubtitles(!showSubtitles)}
                    className={`w-11 h-6 rounded-full transition-colors relative ${
                      showSubtitles ? 'bg-primary' : 'bg-gray-300'
                    }`}
                  >
                    <div
                      className={`absolute top-0.5 w-5 h-5 bg-white rounded-full transition-transform ${
                        showSubtitles ? 'right-0.5' : 'left-0.5'
                      }`}
                    />
                  </button>
                </div>
                <div className="flex items-center justify-between">
                  <span className="text-sm text-gray-900">자동 재생</span>
                  <button
                    onClick={() => setIsAutoPlaying(!isAutoPlaying)}
                    className={`w-11 h-6 rounded-full transition-colors relative ${
                      isAutoPlaying ? 'bg-primary' : 'bg-gray-300'
                    }`}
                  >
                    <div
                      className={`absolute top-0.5 w-5 h-5 bg-white rounded-full transition-transform ${
                        isAutoPlaying ? 'right-0.5' : 'left-0.5'
                      }`}
                    />
                  </button>
                </div>
              </div>
            </div>

            {/* Footer - Fixed */}
            <div className="px-5 py-3 border-t border-gray-200 flex-shrink-0">
              <Button
                onClick={() => setShowSettingsDialog(false)}
                className="w-full h-10 rounded-xl bg-primary hover:bg-primary/90"
              >
                Apply Settings
              </Button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
