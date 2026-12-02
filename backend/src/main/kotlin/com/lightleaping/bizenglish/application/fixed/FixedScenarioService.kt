package com.lightleaping.bizenglish.application.fixed

import com.fasterxml.jackson.databind.ObjectMapper
import com.lightleaping.bizenglish.domain.FixedScenario
import com.lightleaping.bizenglish.domain.FixedScenarioProgress
import com.lightleaping.bizenglish.repository.FixedScenarioRepository
import com.lightleaping.bizenglish.repository.FixedScenarioProgressRepository
import org.springframework.stereotype.Service
import java.time.LocalDateTime

@Service
class FixedScenarioService(
    private val fixedScenarioRepository: FixedScenarioRepository,
    private val fixedScenarioProgressRepository: FixedScenarioProgressRepository,
    private val objectMapper: ObjectMapper
) {
    
    fun getAllFixedScenarios(): List<FixedScenario> {
        return fixedScenarioRepository.findByIsActiveTrue()
    }
    
    fun getFixedScenarioById(scenarioId: String): FixedScenario? {
        return fixedScenarioRepository.findByScenarioId(scenarioId)
    }
    
    fun getFixedScenariosByCategory(category: String): List<FixedScenario> {
        return fixedScenarioRepository.findByCategoryAndIsActiveTrue(category)
    }
    
    fun getFixedScenariosByDifficulty(difficulty: String): List<FixedScenario> {
        return fixedScenarioRepository.findByDifficultyAndIsActiveTrue(difficulty)
    }
    
    fun getUserProgress(userId: Long): List<FixedScenarioProgress> {
        return fixedScenarioProgressRepository.findByUserId(userId)
    }
    
    fun startFixedScenario(userId: Long, scenarioId: String): Map<String, Any> {
        val scenario = fixedScenarioRepository.findByScenarioId(scenarioId)
        if (scenario == null) {
            return mapOf("success" to false, "error" to "Scenario not found")
        }
        
        val existingProgress = fixedScenarioProgressRepository.findByUserIdAndScenarioId(userId, scenarioId)
        val progress = existingProgress ?: FixedScenarioProgress(
            userId = userId,
            scenarioId = scenarioId,
            totalStages = getTotalStages(scenario),
            attemptCount = 0
        )
        
        val updatedProgress = progress.copy(
            attemptCount = progress.attemptCount + 1,
            lastAttemptAt = LocalDateTime.now()
        )
        
        fixedScenarioProgressRepository.save(updatedProgress)
        
        val scenarioContent = objectMapper.readValue(scenario.content, Map::class.java) as Map<String, Any>
        
        return mapOf(
            "success" to true,
            "scenario" to mapOf(
                "id" to scenario.id,
                "scenarioId" to scenario.scenarioId,
                "title" to scenario.title,
                "description" to scenario.description,
                "difficulty" to scenario.difficulty,
                "estimatedDuration" to scenario.estimatedDuration,
                "category" to scenario.category,
                "content" to scenarioContent,
                "objectives" to objectMapper.readValue(scenario.objectives, List::class.java),
                "keyPhrases" to objectMapper.readValue(scenario.keyPhrases, List::class.java)
            ),
            "progress" to mapOf(
                "currentStage" to updatedProgress.currentStage,
                "totalStages" to updatedProgress.totalStages,
                "isCompleted" to updatedProgress.isCompleted,
                "bestScore" to updatedProgress.bestScore,
                "attemptCount" to updatedProgress.attemptCount
            )
        )
    }
    
    fun updateProgress(userId: Long, scenarioId: String, currentStage: Int, score: Int): Map<String, Any> {
        val progress = fixedScenarioProgressRepository.findByUserIdAndScenarioId(userId, scenarioId)
        if (progress == null) {
            return mapOf("success" to false, "error" to "Progress not found")
        }
        
        val isCompleted = currentStage >= progress.totalStages
        val updatedProgress = progress.copy(
            currentStage = currentStage,
            bestScore = maxOf(progress.bestScore, score),
            isCompleted = isCompleted,
            completedAt = if (isCompleted) LocalDateTime.now() else null
        )
        
        fixedScenarioProgressRepository.save(updatedProgress)
        
        return mapOf(
            "success" to true,
            "progress" to mapOf(
                "currentStage" to updatedProgress.currentStage,
                "totalStages" to updatedProgress.totalStages,
                "isCompleted" to updatedProgress.isCompleted,
                "bestScore" to updatedProgress.bestScore,
                "attemptCount" to updatedProgress.attemptCount
            )
        )
    }
    
    private fun getTotalStages(scenario: FixedScenario): Int {
        return try {
            val content = objectMapper.readValue(scenario.content, Map::class.java) as Map<String, Any>
            val stages = content["stages"] as? List<*>
            stages?.size ?: 1
        } catch (e: Exception) {
            1
        }
    }
    
    fun initializeDefaultFixedScenarios() {
        if (fixedScenarioRepository.count() == 0L) {
            val defaultScenarios = listOf(
                FixedScenario(
                    scenarioId = "delayed_report",
                    title = "Delayed Project Report",
                    description = "Learn how to communicate project delays professionally",
                    difficulty = "intermediate",
                    estimatedDuration = 15,
                    category = "developer",
                    content = """{
                        "characters": [
                            {
                                "id": "manager_1",
                                "name": "Sarah Johnson",
                                "role": "Project Manager",
                                "personality": "Professional but understanding",
                                "emoji": "👩‍💼"
                            }
                        ],
                        "stages": [
                            {
                                "id": "stage_1",
                                "title": "Initial Meeting",
                                "description": "Manager asks about project status",
                                "characterId": "manager_1",
                                "message": "Hi, I wanted to check on the status of the Q4 project. How are things progressing?",
                                "choices": [
                                    {
                                        "id": "choice_1",
                                        "text": "Everything is on track",
                                        "isCorrect": false,
                                        "feedback": "This is not honest communication"
                                    },
                                    {
                                        "id": "choice_2",
                                        "text": "I need to discuss some challenges we're facing",
                                        "isCorrect": true,
                                        "feedback": "Good approach to be transparent"
                                    }
                                ],
                                "isFreeInput": true,
                                "objectives": ["Be honest about delays", "Explain the situation clearly"],
                                "keyPhrases": ["I need to discuss", "challenges we're facing", "project timeline"]
                            },
                            {
                                "id": "stage_2",
                                "title": "Explaining the Delay",
                                "description": "Explain the reasons for the delay",
                                "characterId": "manager_1",
                                "message": "I understand there are challenges. Can you tell me more about what's causing the delay?",
                                "choices": [
                                    {
                                        "id": "choice_3",
                                        "text": "It's not my fault",
                                        "isCorrect": false,
                                        "feedback": "Avoid blaming others"
                                    },
                                    {
                                        "id": "choice_4",
                                        "text": "We encountered unexpected technical issues with the third-party API integration",
                                        "isCorrect": true,
                                        "feedback": "Good professional explanation with specific details"
                                    }
                                ],
                                "isFreeInput": true,
                                "objectives": ["Explain technical issues", "Take responsibility"],
                                "keyPhrases": ["unexpected technical issues", "encountered", "challenges", "API integration"]
                            },
                            {
                                "id": "stage_3",
                                "title": "Proposing Solutions",
                                "description": "Propose solutions to address the delay",
                                "characterId": "manager_1",
                                "message": "What are our options to get back on track? We need to deliver this to the client by next Friday.",
                                "choices": [
                                    {
                                        "id": "choice_5",
                                        "text": "I don't know, we'll see",
                                        "isCorrect": false,
                                        "feedback": "Unprofessional, need concrete solutions"
                                    },
                                    {
                                        "id": "choice_6",
                                        "text": "I can work overtime this week and explore alternative solutions to meet the deadline",
                                        "isCorrect": true,
                                        "feedback": "Good proactive approach with commitment"
                                    }
                                ],
                                "isFreeInput": true,
                                "objectives": ["Propose concrete solutions", "Show commitment"],
                                "keyPhrases": ["work overtime", "alternative solutions", "meet the deadline"]
                            },
                            {
                                "id": "stage_4",
                                "title": "Final Agreement",
                                "description": "Reach agreement on the plan",
                                "characterId": "manager_1",
                                "message": "I appreciate your commitment. Let's set up daily check-ins to monitor progress. Is there anything else you need from me?",
                                "choices": [
                                    {
                                        "id": "choice_7",
                                        "text": "No, I'll handle it",
                                        "isCorrect": false,
                                        "feedback": "Missed opportunity to ask for support"
                                    },
                                    {
                                        "id": "choice_8",
                                        "text": "Thank you for your support. I'll keep you updated on progress and let you know if I need any additional resources",
                                        "isCorrect": true,
                                        "feedback": "Professional closing with clear communication plan"
                                    }
                                ],
                                "isFreeInput": true,
                                "objectives": ["Express gratitude", "Set communication expectations"],
                                "keyPhrases": ["thank you for your support", "keep you updated", "additional resources"]
                            }
                        ]
                    }""",
                    objectives = """["Communicate delays professionally", "Explain technical issues clearly", "Take responsibility"]""",
                    keyPhrases = """["I need to discuss", "challenges we're facing", "unexpected technical issues", "project timeline"]"""
                ),
                FixedScenario(
                    scenarioId = "code_review",
                    title = "Code Review Discussion",
                    description = "Learn how to discuss code reviews professionally",
                    difficulty = "intermediate",
                    estimatedDuration = 20,
                    category = "developer",
                    content = """{
                        "characters": [
                            {
                                "id": "senior_dev_1",
                                "name": "Mike Chen",
                                "role": "Senior Developer",
                                "personality": "Direct but helpful",
                                "emoji": "👨‍💻"
                            }
                        ],
                        "stages": [
                            {
                                "id": "stage_1",
                                "title": "Code Review Request",
                                "description": "Senior developer requests code review",
                                "characterId": "senior_dev_1",
                                "message": "I've reviewed your pull request. There are a few things we need to discuss.",
                                "choices": [
                                    {
                                        "id": "choice_1",
                                        "text": "What's wrong with my code?",
                                        "isCorrect": false,
                                        "feedback": "Too defensive approach"
                                    },
                                    {
                                        "id": "choice_2",
                                        "text": "I'd appreciate your feedback and guidance on how to improve",
                                        "isCorrect": true,
                                        "feedback": "Good professional attitude"
                                    }
                                ],
                                "isFreeInput": true,
                                "objectives": ["Accept feedback positively", "Ask for specific guidance"],
                                "keyPhrases": ["I'd appreciate your feedback", "specific guidance", "code review"]
                            },
                            {
                                "id": "stage_2",
                                "title": "Specific Feedback Discussion",
                                "description": "Discuss specific code issues",
                                "characterId": "senior_dev_1",
                                "message": "The main issue is with error handling in the authentication module. How would you approach fixing this?",
                                "choices": [
                                    {
                                        "id": "choice_3",
                                        "text": "I'll just add more try-catch blocks",
                                        "isCorrect": false,
                                        "feedback": "Too simplistic, need proper error handling strategy"
                                    },
                                    {
                                        "id": "choice_4",
                                        "text": "I'll implement proper error handling with specific exception types and user-friendly error messages",
                                        "isCorrect": true,
                                        "feedback": "Good comprehensive approach to error handling"
                                    }
                                ],
                                "isFreeInput": true,
                                "objectives": ["Understand technical feedback", "Propose solutions"],
                                "keyPhrases": ["proper error handling", "exception types", "user-friendly error messages"]
                            },
                            {
                                "id": "stage_3",
                                "title": "Learning and Improvement",
                                "description": "Discuss learning opportunities",
                                "characterId": "senior_dev_1",
                                "message": "Great approach. Also, consider using design patterns for better code organization. Would you like me to show you some examples?",
                                "choices": [
                                    {
                                        "id": "choice_5",
                                        "text": "No, I know design patterns",
                                        "isCorrect": false,
                                        "feedback": "Missed learning opportunity"
                                    },
                                    {
                                        "id": "choice_6",
                                        "text": "Yes, I'd love to learn more about design patterns and how they apply to this situation",
                                        "isCorrect": true,
                                        "feedback": "Good learning attitude"
                                    }
                                ],
                                "isFreeInput": true,
                                "objectives": ["Show willingness to learn", "Ask for mentorship"],
                                "keyPhrases": ["I'd love to learn more", "design patterns", "apply to this situation"]
                            }
                        ]
                    }""",
                    objectives = """["Accept feedback positively", "Ask for specific guidance", "Implement suggestions"]""",
                    keyPhrases = """["I'd appreciate your feedback", "specific guidance", "code review", "pull request"]"""
                ),
                FixedScenario(
                    scenarioId = "meeting_presentation",
                    title = "Team Meeting Presentation",
                    description = "Learn how to present ideas in team meetings",
                    difficulty = "advanced",
                    estimatedDuration = 25,
                    category = "business",
                    content = """{
                        "characters": [
                            {
                                "id": "team_lead_1",
                                "name": "Emily Rodriguez",
                                "role": "Team Lead",
                                "personality": "Supportive but analytical",
                                "emoji": "👩‍💼"
                            }
                        ],
                        "stages": [
                            {
                                "id": "stage_1",
                                "title": "Presenting Your Idea",
                                "description": "Present your idea to the team",
                                "characterId": "team_lead_1",
                                "message": "Thank you for joining. Please go ahead and present your proposal.",
                                "choices": [
                                    {
                                        "id": "choice_1",
                                        "text": "I think we should do this",
                                        "isCorrect": false,
                                        "feedback": "Too vague, need more structure"
                                    },
                                    {
                                        "id": "choice_2",
                                        "text": "I'd like to propose a solution to improve our workflow efficiency",
                                        "isCorrect": true,
                                        "feedback": "Good professional opening"
                                    }
                                ],
                                "isFreeInput": true,
                                "objectives": ["Present ideas clearly", "Use professional language"],
                                "keyPhrases": ["I'd like to propose", "solution to improve", "workflow efficiency"]
                            },
                            {
                                "id": "stage_2",
                                "title": "Handling Questions",
                                "description": "Address team questions about the proposal",
                                "characterId": "team_lead_1",
                                "message": "That sounds interesting. What specific benefits do you see, and what would be the implementation timeline?",
                                "choices": [
                                    {
                                        "id": "choice_3",
                                        "text": "It will be better, trust me",
                                        "isCorrect": false,
                                        "feedback": "Need specific details and evidence"
                                    },
                                    {
                                        "id": "choice_4",
                                        "text": "Based on my analysis, this could reduce our processing time by 30% and we could implement it within 2-3 weeks",
                                        "isCorrect": true,
                                        "feedback": "Good specific response with data and timeline"
                                    }
                                ],
                                "isFreeInput": true,
                                "objectives": ["Provide specific details", "Support claims with data"],
                                "keyPhrases": ["based on my analysis", "reduce processing time", "implement within"]
                            },
                            {
                                "id": "stage_3",
                                "title": "Addressing Concerns",
                                "description": "Handle team concerns about the proposal",
                                "characterId": "team_lead_1",
                                "message": "Some team members are concerned about the learning curve. How would you address this?",
                                "choices": [
                                    {
                                        "id": "choice_5",
                                        "text": "They'll figure it out",
                                        "isCorrect": false,
                                        "feedback": "Need to address concerns professionally"
                                    },
                                    {
                                        "id": "choice_6",
                                        "text": "I'll provide comprehensive training sessions and create detailed documentation to support the team during the transition",
                                        "isCorrect": true,
                                        "feedback": "Good proactive approach to address concerns"
                                    }
                                ],
                                "isFreeInput": true,
                                "objectives": ["Address concerns professionally", "Propose support measures"],
                                "keyPhrases": ["comprehensive training sessions", "detailed documentation", "support the team"]
                            }
                        ]
                    }""",
                    objectives = """["Present ideas clearly", "Use professional language", "Handle questions professionally"]""",
                    keyPhrases = """["I'd like to propose", "solution to improve", "workflow", "team meeting"]"""
                ),
                FixedScenario(
                    scenarioId = "client_meeting",
                    title = "Client Meeting - Project Update",
                    description = "Learn how to communicate with clients professionally",
                    difficulty = "intermediate",
                    estimatedDuration = 20,
                    category = "business",
                    content = """{
                        "characters": [
                            {
                                "id": "client_1",
                                "name": "David Kim",
                                "role": "Client Project Manager",
                                "personality": "Detail-oriented and results-focused",
                                "emoji": "👨‍💼"
                            }
                        ],
                        "stages": [
                            {
                                "id": "stage_1",
                                "title": "Project Status Update",
                                "description": "Client asks for project status",
                                "characterId": "client_1",
                                "message": "Good morning. I'd like to get an update on the website development project. How is everything progressing?",
                                "choices": [
                                    {
                                        "id": "choice_1",
                                        "text": "It's going well",
                                        "isCorrect": false,
                                        "feedback": "Too vague, client needs specific details"
                                    },
                                    {
                                        "id": "choice_2",
                                        "text": "We're on track with the timeline. Let me share the current progress",
                                        "isCorrect": true,
                                        "feedback": "Good professional response with specific information"
                                    }
                                ],
                                "isFreeInput": true,
                                "objectives": ["Provide specific updates", "Use professional language"],
                                "keyPhrases": ["on track with timeline", "current progress", "project status"]
                            },
                            {
                                "id": "stage_2",
                                "title": "Addressing Concerns",
                                "description": "Client expresses concerns about timeline",
                                "characterId": "client_1",
                                "message": "I'm concerned about the delivery date. Can you ensure we meet the deadline?",
                                "choices": [
                                    {
                                        "id": "choice_3",
                                        "text": "Don't worry, we'll figure it out",
                                        "isCorrect": false,
                                        "feedback": "Unprofessional and vague response"
                                    },
                                    {
                                        "id": "choice_4",
                                        "text": "I understand your concern. Let me review our current timeline and provide you with a detailed plan",
                                        "isCorrect": true,
                                        "feedback": "Professional and reassuring response"
                                    }
                                ],
                                "isFreeInput": true,
                                "objectives": ["Address concerns professionally", "Provide reassurance"],
                                "keyPhrases": ["I understand your concern", "detailed plan", "timeline review"]
                            }
                        ]
                    }""",
                    objectives = """["Provide specific updates", "Address concerns professionally", "Maintain client confidence"]""",
                    keyPhrases = """["on track with timeline", "current progress", "I understand your concern", "detailed plan"]"""
                ),
                FixedScenario(
                    scenarioId = "bug_report",
                    title = "Bug Report Discussion",
                    description = "Learn how to discuss technical issues with non-technical stakeholders",
                    difficulty = "intermediate",
                    estimatedDuration = 18,
                    category = "developer",
                    content = """{
                        "characters": [
                            {
                                "id": "product_manager_1",
                                "name": "Lisa Wang",
                                "role": "Product Manager",
                                "personality": "Business-focused, needs clear explanations",
                                "emoji": "👩‍💼"
                            }
                        ],
                        "stages": [
                            {
                                "id": "stage_1",
                                "title": "Bug Discovery",
                                "description": "Product manager reports a bug",
                                "characterId": "product_manager_1",
                                "message": "Users are reporting that the login feature isn't working properly. Can you investigate this issue?",
                                "choices": [
                                    {
                                        "id": "choice_1",
                                        "text": "It's probably a database issue",
                                        "isCorrect": false,
                                        "feedback": "Too technical, need clearer explanation"
                                    },
                                    {
                                        "id": "choice_2",
                                        "text": "I'll investigate this issue immediately and provide you with a detailed analysis",
                                        "isCorrect": true,
                                        "feedback": "Professional and clear response"
                                    }
                                ],
                                "isFreeInput": true,
                                "objectives": ["Acknowledge the issue", "Provide clear timeline"],
                                "keyPhrases": ["investigate this issue", "detailed analysis", "immediately"]
                            },
                            {
                                "id": "stage_2",
                                "title": "Technical Explanation",
                                "description": "Explain the technical issue in business terms",
                                "characterId": "product_manager_1",
                                "message": "What's causing this login problem? Our users are getting frustrated.",
                                "choices": [
                                    {
                                        "id": "choice_3",
                                        "text": "The authentication service is down",
                                        "isCorrect": false,
                                        "feedback": "Too technical, explain in business terms"
                                    },
                                    {
                                        "id": "choice_4",
                                        "text": "The system that handles user logins is experiencing issues. This affects our users' ability to access their accounts",
                                        "isCorrect": true,
                                        "feedback": "Good explanation in business terms"
                                    }
                                ],
                                "isFreeInput": true,
                                "objectives": ["Explain technical issues clearly", "Use business language"],
                                "keyPhrases": ["system that handles", "experiencing issues", "affects users"]
                            }
                        ]
                    }""",
                    objectives = """["Explain technical issues clearly", "Use business language", "Provide clear timelines"]""",
                    keyPhrases = """["investigate this issue", "detailed analysis", "system that handles", "experiencing issues"]"""
                )
            )
            
            fixedScenarioRepository.saveAll(defaultScenarios)
            println("📚 Default fixed scenarios initialized")
        }
    }
}
