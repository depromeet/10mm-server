package com.depromeet.domain.reaction.dto.response;

import com.depromeet.domain.reaction.domain.EmojiType;
import io.swagger.v3.oas.annotations.media.Schema;

public record ReactionCountResponse(
        @Schema(description = "이모지 타입", defaultValue = "PURPLE_HEART") EmojiType emojiType,
        @Schema(description = "리액션 수", defaultValue = "1") Long count) {}
