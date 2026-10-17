package ddns.wadosm.notify;

import io.micronaut.context.annotation.ConfigurationProperties;

/**
 * @param enabled   Slack messages are sent; otherwise they are only logged
 * @param tokenFile bot token (xoxb-...), the same the slack-msg tool uses; read on every send, never logged
 * @param appUrl    linked from every message
 * @param stateFile which problems are already announced, so a restart does not repeat a message
 */
@ConfigurationProperties("dziennik.notify")
public record NotifyProperties(boolean enabled, String tokenFile, String channel, String appUrl, String stateFile) {
}
