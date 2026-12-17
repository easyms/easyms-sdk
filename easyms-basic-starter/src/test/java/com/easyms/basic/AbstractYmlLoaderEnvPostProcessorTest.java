package com.easyms.basic;

import org.junit.jupiter.api.Test;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.PropertySource;
import org.springframework.core.env.StandardEnvironment;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AbstractYmlLoaderEnvPostProcessorTest {

    private static final String YML = "starter-defaults.yml";

    private final AbstractYmlLoaderEnvPostProcessor loader = new TestYmlLoader(YML);

    @Test
    void should_keep_only_the_profileless_document_when_no_profile_is_active() throws IOException {
        StandardEnvironment environment = new StandardEnvironment();

        List<PropertySource<?>> sources = loader.loadYml(YML, environment);

        assertThat(sources).hasSize(1);
        assertThat(sources.get(0).getProperty("easyms.loader.scope")).isEqualTo("default");
    }

    @Test
    void should_add_the_active_profile_document_before_the_profileless_one() throws IOException {
        StandardEnvironment environment = new StandardEnvironment();
        environment.setActiveProfiles("alpha");

        List<PropertySource<?>> sources = loader.loadYml(YML, environment);

        assertThat(sources).hasSize(2);
        assertThat(sources.get(0).getProperty("easyms.loader.scope")).isEqualTo("alpha");
        assertThat(sources.get(1).getProperty("easyms.loader.scope")).isEqualTo("default");
    }

    @Test
    void should_match_any_profile_of_a_comma_separated_declaration() throws IOException {
        StandardEnvironment environment = new StandardEnvironment();
        environment.setActiveProfiles("gamma");

        List<PropertySource<?>> sources = loader.loadYml(YML, environment);

        assertThat(sources).hasSize(2);
        assertThat(sources.get(0).getProperty("easyms.loader.scope")).isEqualTo("beta-gamma");
    }

    @Test
    void should_fail_when_the_declared_yml_is_absent() {
        AbstractYmlLoaderEnvPostProcessor missing = new TestYmlLoader("no-such-file.yml");

        assertThatThrownBy(() -> missing.postProcessEnvironment(new StandardEnvironment(), null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("no-such-file.yml");
    }

    @Test
    void should_expose_the_starter_defaults_in_the_environment() {
        StandardEnvironment environment = new StandardEnvironment();

        loader.postProcessEnvironment(environment, null);

        assertThat(environment.getProperty("easyms.loader.scope")).isEqualTo("default");
    }

    @Test
    void should_never_override_a_value_already_held_by_the_application() {
        StandardEnvironment environment = new StandardEnvironment();
        environment.getPropertySources().addFirst(
                new MapPropertySource("application", Map.of("easyms.loader.scope", "set-by-the-application")));

        loader.postProcessEnvironment(environment, null);

        assertThat(environment.getProperty("easyms.loader.scope")).isEqualTo("set-by-the-application");
    }

    private static final class TestYmlLoader extends AbstractYmlLoaderEnvPostProcessor {

        private final String ymlFileName;

        private TestYmlLoader(String ymlFileName) {
            this.ymlFileName = ymlFileName;
        }

        @Override
        protected String getYmlFileName() {
            return ymlFileName;
        }
    }
}
