/*
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by
 * the European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy of the Licence at:
 *
 *   https://joinup.ec.europa.eu/software/page/eupl
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the Licence is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the Licence for the specific language governing permissions and
 * limitations under the Licence.
 */

package org.rutebanken.irkalla.config;

import org.apache.camel.Endpoint;
import org.apache.camel.builder.RouteBuilder;
import org.apache.camel.component.google.pubsub.GooglePubsubEndpoint;
import org.apache.camel.impl.DefaultCamelContext;
import org.apache.camel.spi.InterceptSendToEndpoint;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CamelConfigTest {

    @Test
    void producerCopiesNoHeadersToAttributes() {
        CamelConfig.OutboundFilteringHeaderFilterStrategy strategy = new CamelConfig.OutboundFilteringHeaderFilterStrategy();

        assertThat(strategy.applyFilterToCamelHeaders("EntityId", "NSR:StopPlace:1", null)).isTrue();
        assertThat(strategy.applyFilterToExternalHeaders("EntityId", "NSR:StopPlace:1", null)).isFalse();
    }

    @Test
    void maxDeliveryAttemptsDefaultsToZero() throws Exception {
        try (DefaultCamelContext context = contextWithConfig()) {
            context.start();

            GooglePubsubEndpoint endpoint = context.getEndpoint("google-pubsub:project:queue", GooglePubsubEndpoint.class);

            assertThat(endpoint.isMaxDeliveryAttemptsExplicitlySet()).isTrue();
            assertThat(endpoint.getMaxDeliveryAttempts()).isZero();
        }
    }

    @Test
    void explicitMaxDeliveryAttemptsIsKept() throws Exception {
        try (DefaultCamelContext context = contextWithConfig()) {
            context.start();

            GooglePubsubEndpoint endpoint = context.getEndpoint("google-pubsub:project:queue?maxDeliveryAttempts=5", GooglePubsubEndpoint.class);

            assertThat(endpoint.getMaxDeliveryAttempts()).isEqualTo(5);
        }
    }

    @Test
    void maxDeliveryAttemptsDefaultsToZeroOnInterceptedEndpoints() throws Exception {
        try (DefaultCamelContext context = contextWithConfig()) {
            context.addRoutes(new RouteBuilder() {
                @Override
                public void configure() {
                    interceptSendToEndpoint("google-pubsub:*").to("mock:intercepted");
                    from("direct:in").autoStartup(false).to("google-pubsub:project:queue");
                }
            });
            context.start();

            Endpoint endpoint = context.getEndpoint("google-pubsub:project:queue");
            GooglePubsubEndpoint pubsub = (GooglePubsubEndpoint) (endpoint instanceof InterceptSendToEndpoint intercepted
                    ? intercepted.getOriginalEndpoint()
                    : endpoint);
            assertThat(pubsub.getMaxDeliveryAttempts()).isZero();
        }
    }

    private static DefaultCamelContext contextWithConfig() {
        DefaultCamelContext context = new DefaultCamelContext();
        new CamelConfig().pubsubMaxDeliveryAttemptsDefault().beforeApplicationStart(context);
        return context;
    }
}
