package org.delcom.ifs25044springbootcashflow;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.SpringBootApplication;

class AppTest {

    @Test
    void appIsSpringBootApplication() {
        assertThat(App.class.isAnnotationPresent(SpringBootApplication.class)).isTrue();
    }
}
