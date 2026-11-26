package bookbridge.model;

import java.util.Objects;

public record Member(String memberId, String fullName, MembershipType type) {
    public Member {
        memberId = LibraryBook.key(memberId);
        fullName = LibraryBook.requireText(fullName, "fullName");
        Objects.requireNonNull(type, "type");
    }
}
