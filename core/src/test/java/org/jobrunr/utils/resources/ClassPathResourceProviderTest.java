package org.jobrunr.utils.resources;

import org.junit.jupiter.api.Test;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ClassPathResourceProviderTest {

    @Test
    void canListChildren() {
        try (ClassPathResourceProvider resourceProvider = new ClassPathResourceProvider()) {
            final Stream<String> folderItems = resourceProvider
                    .listAllChildrenOnClasspath(ClassPathResourceProviderTest.class, "somefolder")
                    .map(path -> path.getFileName().toString());

            assertThat(folderItems).contains("file1.txt", "file2.txt");
        }
    }

    @Test
    void canListChildrenInJar() {
        try (ClassPathResourceProvider resourceProvider = new ClassPathResourceProvider()) {
            final Stream<String> folderItems = resourceProvider
                    .listAllChildrenOnClasspath(Test.class)
                    .map(path -> path.getFileName().toString());

            assertThat(folderItems).contains("Test.class", "Tags.class");
        }
    }

    @Test
    void classPathResourceProviderDoesNotRunWithoutTheLock() throws Exception {
        CountDownLatch firstIsOpen = new CountDownLatch(1);
        CountDownLatch closeFirst = new CountDownLatch(1);
        CompletableFuture<Void> first = CompletableFuture.runAsync(() -> {
            try (ClassPathResourceProvider ignored = new ClassPathResourceProvider()) {
                firstIsOpen.countDown();
                closeFirst.await(30, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        assertThat(firstIsOpen.await(5, TimeUnit.SECONDS)).isTrue();

        try {
            assertThatThrownBy(ClassPathResourceProvider::new)
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Unable to open lock");
        } finally {
            closeFirst.countDown();
        }
        first.get(30, TimeUnit.SECONDS);

        try (ClassPathResourceProvider resourceProvider = new ClassPathResourceProvider()) {
            assertThat(resourceProvider.listAllChildrenOnClasspath(ClassPathResourceProviderTest.class, "somefolder")).isNotEmpty();
        }
    }

    @Test
    void classPathResourceProviderIsThreadsafe() throws InterruptedException {
        AtomicInteger atomicInteger = new AtomicInteger();
        CountDownLatch countDownLatch = new CountDownLatch(3);
        final Thread thread1 = new Thread(() -> useClassPathResourceProvider(atomicInteger, countDownLatch));
        final Thread thread2 = new Thread(() -> useClassPathResourceProvider(atomicInteger, countDownLatch));
        final Thread thread3 = new Thread(() -> useClassPathResourceProvider(atomicInteger, countDownLatch));

        thread1.start();
        thread2.start();
        thread3.start();

        countDownLatch.await(10, TimeUnit.SECONDS);
        assertThat(atomicInteger.get()).isEqualTo(300);
    }

    private void useClassPathResourceProvider(AtomicInteger atomicInteger, CountDownLatch countDownLatch) {
        for (int i = 0; i < 100; i++) {
            try (ClassPathResourceProvider resourceProvider = new ClassPathResourceProvider()) {
                final Stream<String> folderItems = resourceProvider
                        .listAllChildrenOnClasspath(Test.class)
                        .map(path -> path.getFileName().toString());

                assertThat(folderItems).contains("Test.class", "Tags.class");
                atomicInteger.incrementAndGet();
            }
        }
        countDownLatch.countDown();
    }
}