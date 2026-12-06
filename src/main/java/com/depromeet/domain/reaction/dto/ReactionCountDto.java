package com.depromeet.domain.reaction.dto;

import com.depromeet.domain.reaction.domain.EmojiType;

public record ReactionCountDto(Long missionRecordId, EmojiType emojiType, Long count) {}
