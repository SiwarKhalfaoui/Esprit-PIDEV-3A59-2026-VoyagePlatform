package tn.esprit.entities;

import java.time.LocalDateTime;

public class RecommendationFeedback extends BaseEntity {

    private boolean liked;
    private String comment;
    private boolean approved;
    private String moderationReason;
    private Integer recommendationId;
    private Integer userId;

    public RecommendationFeedback() {
        super();
    }

    public RecommendationFeedback(int id, boolean liked, String comment, boolean approved,
                                  String moderationReason, LocalDateTime createdAt,
                                  Integer recommendationId, Integer userId) {
        this.id = id;
        this.liked = liked;
        this.comment = comment;
        this.approved = approved;
        this.moderationReason = moderationReason;
        this.createdAt = createdAt;
        this.recommendationId = recommendationId;
        this.userId = userId;
    }

    public boolean isLiked() {
        return liked;
    }

    public void setLiked(boolean liked) {
        this.liked = liked;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }

    public boolean isApproved() {
        return approved;
    }

    public void setApproved(boolean approved) {
        this.approved = approved;
    }

    public String getModerationReason() {
        return moderationReason;
    }

    public void setModerationReason(String moderationReason) {
        this.moderationReason = moderationReason;
    }

    public Integer getRecommendationId() {
        return recommendationId;
    }

    public void setRecommendationId(Integer recommendationId) {
        this.recommendationId = recommendationId;
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }
}
