package com.fabrication.entity;

import jakarta.persistence.*;

@Entity @Table(name = "faq_items")
public class FaqItem extends BaseEntity {
    @Column(nullable = false, length = 300) private String question;
    @Column(nullable = false, length = 2500) private String answer;
    @Column(length = 80) private String category;
    @Column(nullable = false) private boolean published = true;
    @Column(nullable = false) private int sortOrder;

    public String getQuestion() { return question; } public void setQuestion(String v) { question = v; }
    public String getAnswer() { return answer; } public void setAnswer(String v) { answer = v; }
    public String getCategory() { return category; } public void setCategory(String v) { category = v; }
    public boolean isPublished() { return published; } public void setPublished(boolean v) { published = v; }
    public int getSortOrder() { return sortOrder; } public void setSortOrder(int v) { sortOrder = v; }
}
