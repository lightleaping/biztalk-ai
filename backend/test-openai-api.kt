import com.fasterxml.jackson.databind.ObjectMapper
import java.net.HttpURLConnection
import java.net.URL

fun main() {
    println("OpenAI API 테스트 시작...")
    
    // 1. 서버 헬스 체크
    testHealthEndpoint()
    
    // 2. AI 피드백 API 테스트
    testAIFeedbackAPI()
}

fun testHealthEndpoint() {
    try {
        val url = URL("http://localhost:8080/health")
        val connection = url.openConnection() as HttpURLConnection
        connection.requestMethod = "GET"
        connection.connectTimeout = 5000
        connection.readTimeout = 5000
        
        val responseCode = connection.responseCode
        println("헬스 체크 응답 코드: $responseCode")
        
        if (responseCode == 200) {
            println("✅ 서버가 정상적으로 실행 중입니다.")
        } else {
            println("❌ 서버 응답 오류: $responseCode")
        }
    } catch (e: Exception) {
        println("❌ 서버 연결 실패: ${e.message}")
    }
}

fun testAIFeedbackAPI() {
    try {
        val url = URL("http://localhost:8080/ai/feedback/simple")
        val connection = url.openConnection() as HttpURLConnection
        connection.requestMethod = "POST"
        connection.setRequestProperty("Content-Type", "application/json")
        connection.doOutput = true
        connection.connectTimeout = 10000
        connection.readTimeout = 30000
        
        val requestBody = """
            {
                "userInput": "I want to discuss the project delay with you",
                "context": "business_meeting"
            }
        """.trimIndent()
        
        connection.outputStream.use { outputStream ->
            outputStream.write(requestBody.toByteArray())
        }
        
        val responseCode = connection.responseCode
        println("AI 피드백 API 응답 코드: $responseCode")
        
        if (responseCode == 200) {
            val response = connection.inputStream.bufferedReader().readText()
            println("✅ AI 피드백 API 응답:")
            println(response)
        } else {
            val errorResponse = connection.errorStream?.bufferedReader()?.readText()
            println("❌ AI 피드백 API 오류: $responseCode")
            println("오류 내용: $errorResponse")
        }
    } catch (e: Exception) {
        println("❌ AI 피드백 API 호출 실패: ${e.message}")
    }
}
