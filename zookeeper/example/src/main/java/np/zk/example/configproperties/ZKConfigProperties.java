package np.zk.example.configproperties;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "zk")
public record ZKConfigProperties(String url,
                                 int sessionTimeoutInMillis,
                                 int connectionTimeoutInMillis) {
}
