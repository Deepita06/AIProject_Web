package tests.ui;

import base.BaseTest;
import org.testng.Assert;
import org.testng.annotations.Parameters;
import org.testng.annotations.Test;
import pages.ChatPage;
import pages.LoginPage;

public class ChatUIValidationTest extends BaseTest {

	@Parameters({ "language" })
	@Test
	public void chatWidgetAndBasicFlow(String language) {
		LoginPage login = new LoginPage(driver);
		login.login("farrukh.mohsin@northbaysolutions.net", "test1234");
		ChatPage chat = new ChatPage(driver);
		chat.switchToChatIframeIfPresent();

		String userMsg = language.equalsIgnoreCase("AR") ? "مرحبا" : "hello";
		chat.sendMessage(userMsg);
		String bot = chat.getLatestBotMessageText();

		Assert.assertFalse(bot.isEmpty(), "Bot returned some text");

		if (language.equalsIgnoreCase("AR")) {
			Assert.assertTrue(chat.isRTL(), "Chat should be RTL for Arabic");
		}
	}
}
