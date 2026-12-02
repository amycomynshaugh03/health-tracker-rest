package ie.setu.selenium

import ie.setu.config.ServerConfig
import ie.setu.helpers.TestDB
import ie.setu.helpers.populateActivityTable
import ie.setu.helpers.populateUserTable
import io.javalin.Javalin
import org.jetbrains.exposed.sql.transactions.transaction
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.openqa.selenium.*
import org.openqa.selenium.chrome.ChromeDriver
import org.openqa.selenium.chrome.ChromeOptions
import java.time.Duration

class AddUserTest {
    private lateinit var driver: WebDriver
    private var baseUrl: String? = null
    private val verificationErrors = StringBuffer()
    var js: JavascriptExecutor? = null
    private lateinit var app: Javalin

    companion object {
        @BeforeAll
        @JvmStatic
        fun setupInMemoryDatabase() {
            TestDB.connect()
        }
    }

    @BeforeEach
    fun setUp() {
        TestDB.reset()
        seedTestData()

        val options = ChromeOptions()
            .addArguments("--headless=new")
            .addArguments("--no-sandbox")
            .addArguments("--disable-dev-shm-usage")
            .addArguments("--window-size=1920,1080")
        driver = ChromeDriver(options)
        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(60))
        js = driver as JavascriptExecutor
    }

    @Test
    @Throws(Exception::class)
    fun testAddUserSuccessfullyAddsToTheDatabase() {
        app = ServerConfig().startJavalinService(0)
        driver.get("http://localhost:${app.port()}/")
        driver.findElement(By.linkText("Users")).click()
        driver.findElement(By.xpath("//main[@id='main-vue']/div/div/div/div/div/div/div/div[2]/button")).click()
        driver.findElement(By.name("name")).click()
        driver.findElement(By.name("name")).clear()
        driver.findElement(By.name("name")).sendKeys("Amy Comyns")
        driver.findElement(By.name("email")).click()
        driver.findElement(By.name("email")).clear()
        driver.findElement(By.name("email")).sendKeys("amy@comyns.com")
        driver.findElement(By.xpath("//main[@id='main-vue']/div/div/div/div/div/div[2]/button")).click()
        driver.findElement(By.linkText("Amy Comyns (amy@comyns.com)")).click()
    }

    @AfterEach
    fun tearDown() {
        if (::driver.isInitialized) {
            driver.quit()
        }
        if (::app.isInitialized) {
            app.stop()
        }
        val verificationErrorString = verificationErrors.toString()
        if (verificationErrorString.isNotEmpty()) {
            throw AssertionError(verificationErrorString)
        }
    }

    private fun seedTestData() {
        transaction {
            populateUserTable()
            populateActivityTable()
        }
    }
}