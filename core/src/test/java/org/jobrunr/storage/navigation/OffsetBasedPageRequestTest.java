package org.jobrunr.storage.navigation;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class OffsetBasedPageRequestTest {

    @Test
    void withLimitCappedAtReducesLimitAboveTheMaximum() {
        OffsetBasedPageRequest pageRequest = new OffsetBasedPageRequest("updatedAt:ASC", 40L, 1_000_000);

        OffsetBasedPageRequest capped = pageRequest.withLimitCappedAt(1000);

        assertThat(capped.getLimit()).isEqualTo(1000);
    }

    @Test
    void withLimitCappedAtKeepsLimitAtOrBelowTheMaximum() {
        OffsetBasedPageRequest pageRequest = new OffsetBasedPageRequest("updatedAt:ASC", 40L, 50);

        OffsetBasedPageRequest capped = pageRequest.withLimitCappedAt(1000);

        assertThat(capped.getLimit()).isEqualTo(50);
    }

    @Test
    void withLimitCappedAtPreservesOrderAndOffset() {
        OffsetBasedPageRequest pageRequest = new OffsetBasedPageRequest("createdAt:DESC", 80L, 1_000_000);

        OffsetBasedPageRequest capped = pageRequest.withLimitCappedAt(1000);

        assertThat(capped.getOrder()).isEqualTo("createdAt:DESC");
        assertThat(capped.getOffset()).isEqualTo(80L);
    }
}
