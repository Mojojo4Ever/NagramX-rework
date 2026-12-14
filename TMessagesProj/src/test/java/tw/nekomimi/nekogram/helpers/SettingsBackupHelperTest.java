package tw.nekomimi.nekogram.helpers;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class SettingsBackupHelperTest {

    /** Every credential setting that exists today must be left out of a "no API keys" export. */
    @Test
    public void currentCredentialKeysAreSecret() {
        String[] secrets = {
                "GoogleCloudTransKey", "DeepLTranslateKey", "LlmApiKey",
                "LlmProviderOpenAIKey", "LlmProviderGeminiKey", "LlmProviderXAIKey", "LlmProviderGroqKey",
                "LlmProviderDeepSeekKey", "LlmProviderCerebrasKey", "LlmProviderOllamaCloudKey",
                "LlmProviderOpenRouterKey", "LlmProviderVercelAIGatewayKey", "LlmProviderVertexKey",
                "TranscribeProviderCfAccountID", "TranscribeProviderCfApiToken",
                "TranscribeProviderGeminiApiKey", "TranscribeProviderOpenAiApiKey",
                "PushServiceTypeUnifiedWebPushPrivateKey", "PushServiceTypeUnifiedWebPushAuthSecret",
        };
        for (String key : secrets) {
            assertTrue(key, SettingsBackupHelper.isSecretSettingKey(key));
        }
    }

    /** Names a future credential would plausibly use. */
    @Test
    public void futureCredentialNamesAreSecret() {
        for (String key : new String[]{"SomeProviderApiKeys", "WebhookSecret", "ProxyPassword", "CloudCredentials"}) {
            assertTrue(key, SettingsBackupHelper.isSecretSettingKey(key));
        }
    }

    /** Ordinary settings must still be exported. */
    @Test
    public void ordinarySettingsAreNotSecret() {
        String[] normal = {
                "HideKeyboardOnChatScroll", "DisableSystemAccount", "TransToLang", "TransInputToLang",
                "LlmModelName", "LlmApiUrl", "LlmProviderPreset", "smoothKeyboard", "lang_code",
        };
        for (String key : normal) {
            assertFalse(key, SettingsBackupHelper.isSecretSettingKey(key));
        }
        assertFalse(SettingsBackupHelper.isSecretSettingKey(null));
    }
}
