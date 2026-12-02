import React, { useState } from 'react';
import { Button } from '../components/ui/button';
import { Progress } from '../components/ui/progress';
import { ArrowRight, MessageCircle, TrendingUp, TrendingDown } from 'lucide-react';
import { ScenarioCharacterChatScreen } from './ScenarioCharacterChatScreen';

interface Character {
  id: string;
  name: string;
  role: string;
  emoji: string;
  previousLikability: number;
  currentLikability: number;
  relationshipLevel: string;
  message: string;
}

interface CharacterLikabilityScreenProps {
  onContinue: () => void;
  characters: Character[];
}

export function CharacterLikabilityScreen({ onContinue, characters }: CharacterLikabilityScreenProps) {
  const [relationshipCharacters, setRelationshipCharacters] = useState(characters);
  const [selectedCharacter, setSelectedCharacter] = useState<Character | null>(null);

  if (selectedCharacter) {
    return (
      <ScenarioCharacterChatScreen
        character={selectedCharacter}
        onBack={() => setSelectedCharacter(null)}
        onRelationshipChange={(currentLikability, relationshipLevel) => {
          setRelationshipCharacters(current => current.map(item => item.id === selectedCharacter.id ? { ...item, currentLikability, relationshipLevel } : item));
          setSelectedCharacter(current => current ? { ...current, currentLikability, relationshipLevel } : current);
        }}
      />
    );
  }

  return (
    <div className="w-full h-full bg-background flex flex-col">
      {/* Header */}
      <div className="px-6 py-4 bg-white border-b border-gray-200">
        <h2 className="text-center">캐릭터 관계</h2>
        <p className="text-sm text-gray-600 text-center mt-1">이번 대화가 관계에 어떻게 반영됐는지 확인하세요</p>
      </div>

      {/* Characters Grid */}
      <div className="flex-1 overflow-y-auto px-6 py-6">
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4 max-w-5xl mx-auto">
          {relationshipCharacters.map((character) => {
            const likabilityChange = character.currentLikability - character.previousLikability;
            const isPositive = likabilityChange > 0;
            const isNegative = likabilityChange < 0;

            return (
              <div
                key={character.id}
                className="bg-white rounded-2xl border border-gray-200 p-4 hover:border-primary transition-all"
              >
                {/* Character Info */}
                <div className="flex flex-col items-center mb-3">
                  <div className="text-4xl mb-2">{character.emoji}</div>
                  <h4 className="text-center text-sm mb-0.5">{character.name}</h4>
                  <p className="text-xs text-gray-500 text-center">{character.role}</p>
                </div>

                {/* Likability */}
                <div className="mb-3">
                  <div className="flex items-center justify-between mb-1.5">
                  <span className="text-xs text-gray-600">호감도</span>
                    <div className="flex items-center gap-1">
                      {isPositive && <TrendingUp size={10} className="text-green-500" />}
                      {isNegative && <TrendingDown size={10} className="text-red-500" />}
                      <span className={`text-xs ${
                        isPositive ? 'text-green-600' : isNegative ? 'text-red-600' : 'text-gray-600'
                      }`}>
                        {character.currentLikability}%
                        {likabilityChange !== 0 && ` (${likabilityChange > 0 ? '+' : ''}${likabilityChange})`}
                      </span>
                    </div>
                  </div>
                  <Progress value={character.currentLikability} className="h-1.5" />
                </div>

                {/* Relationship Level */}
                <div className="mb-3 px-2 py-1 bg-blue-50 border border-blue-200 rounded-lg text-center">
                  <p className="text-xs text-primary">{character.relationshipLevel}</p>
                </div>

                {/* Character Message */}
                <div className="mb-3 p-2 bg-gray-50 rounded-lg">
                  <p className="text-xs text-gray-600 italic line-clamp-2">"{character.message}"</p>
                </div>

                {/* Chat Button */}
                <Button
                  onClick={() => setSelectedCharacter(character)}
                  className="w-full bg-accent hover:bg-accent/90 text-white py-2 rounded-lg flex items-center justify-center gap-1.5 h-8"
                >
                  <MessageCircle size={12} />
                  <span className="text-xs">이 인물과 대화하기</span>
                </Button>
              </div>
            );
          })}
        </div>
      </div>

      {/* Bottom Action */}
      <div className="px-6 py-4 bg-white border-t border-gray-200">
        <Button
          onClick={onContinue}
          className="w-full h-12 bg-primary hover:bg-primary/90 text-white rounded-xl flex items-center justify-center gap-2"
        >
          <span>획득 보상 확인</span>
          <ArrowRight size={18} />
        </Button>
      </div>
    </div>
  );
}
