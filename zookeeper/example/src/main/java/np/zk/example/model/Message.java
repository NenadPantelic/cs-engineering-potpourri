package np.zk.example.model;

import java.util.List;

public record Message(String message, List<Person> persons) {
}
