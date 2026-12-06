package com.depromeet.domain.reaction.dao;

import com.depromeet.domain.reaction.domain.EmojiType;
import com.depromeet.domain.reaction.domain.Reaction;
import com.depromeet.domain.reaction.dto.ReactionCountDto;
import java.util.List;
import java.util.Map;

public interface ReactionRepositoryCustom {

    Map<EmojiType, List<Reaction>> findAllGroupByEmoji(Long missionRecordId);

    List<Reaction> findAllWithMemberByMissionRecordIdIn(List<Long> missionRecordIds);

    List<ReactionCountDto> countGroupByEmojiByMissionRecordIdIn(List<Long> missionRecordIds);
}
