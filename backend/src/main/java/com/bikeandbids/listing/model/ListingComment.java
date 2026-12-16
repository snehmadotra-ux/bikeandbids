package com.bikeandbids.listing.model;

import com.bikeandbids.auth.model.User;
import com.bikeandbids.common.model.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "listing_comments")
public class ListingComment extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "listing_id", nullable = false)
    private BikeListing listing;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "author_id", nullable = false)
    private User author;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id")
    private ListingComment parent;

    @Column(name = "body", nullable = false, columnDefinition = "TEXT")
    private String body;

    protected ListingComment() {
    }

    public ListingComment(BikeListing listing, User author, ListingComment parent, String body) {
        this.listing = listing;
        this.author = author;
        this.parent = parent;
        this.body = body;
    }

    public BikeListing getListing() {
        return listing;
    }

    public User getAuthor() {
        return author;
    }

    public ListingComment getParent() {
        return parent;
    }

    public String getBody() {
        return body;
    }
}
