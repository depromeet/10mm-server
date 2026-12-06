package com.depromeet.domain.reaction.dao;

import static com.depromeet.domain.reaction.domain.QReaction.reaction;
import static com.querydsl.core.group.GroupBy.groupBy;
import static com.querydsl.core.group.GroupBy.list;
import static com.querydsl.core.types.Projections.*;

import com.depromeet.domain.reaction.domain.EmojiType;
import com.depromeet.domain.reaction.domain.Reaction;
import com.depromeet.domain.reaction.dto.ReactionCountDto;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class ReactionRepositoryImpl implements ReactionRepositoryCustom {

    private final JPAQueryFactory jpaQueryFactory;

    @Override
    public Map<EmojiType, List<Reaction>> findAllGroupByEmoji(Long missionRecordId) {
        return jpaQueryFactory
                .selectFrom(reaction)
                .innerJoin(reaction.member)
                .where(reaction.missionRecord.id.eq(missionRecordId))
                .orderBy(reaction.createdAt.desc())
                .fetchJoin()
                .transform(groupBy(reaction.emojiType).as(list(reaction)));
    }

    @Override
    public List<Reaction> findAllWithMemberByMissionRecordIdIn(List<Long> missionRecordIds) {
        return jpaQueryFactory
                .selectFrom(reaction)
                .innerJoin(reaction.member)
                .fetchJoin()
                .where(reaction.missionRecord.id.in(missionRecordIds))
                .orderBy(reaction.createdAt.desc())
                .fetch();
    }

    @Override
    public List<ReactionCountDto> countGroupByEmojiByMissionRecordIdIn(
            List<Long> missionRecordIds) {
        return jpaQueryFactory
                .select(
                        constructor(
                                ReactionCountDto.class,
                                reaction.missionRecord.id,
                                reaction.emojiType,
                                reaction.count()))
                .from(reaction)
                .where(reaction.missionRecord.id.in(missionRecordIds))
                .groupBy(reaction.missionRecord.id, reaction.emojiType)
                .fetch();
    }
}
