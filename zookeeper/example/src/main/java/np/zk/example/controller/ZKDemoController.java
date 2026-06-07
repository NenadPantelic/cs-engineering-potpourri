package np.zk.example.controller;

import jakarta.servlet.http.HttpServletRequest;
import np.zk.example.cluster.ClusterInfoService;
import np.zk.example.model.ClusterInfo;
import np.zk.example.model.Person;
import np.zk.example.storage.DataStorage;
import np.zk.example.util.HostUtil;
import np.zk.example.zk.ZKManager;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.util.List;

@RestController
@RequestMapping("/persons")
public class ZKDemoController {

    private static final String SAVE_PERSON_URL_FORMAT = "http://%s/persons/%d/%s";
    private static final String BROADCAST_RESPONSE_MESSAGE_FORMAT = "Successfully updated %d nodes";

    private final DataStorage dataStorage;
    private final ClusterInfoService clusterInfoService;
    private final ZKManager zkManager;

    private final RestTemplate restTemplate = new RestTemplate();

    public ZKDemoController(DataStorage dataStorage,
                            ClusterInfoService clusterInfoService,
                            ZKManager zkManager) {
        this.dataStorage = dataStorage;
        this.clusterInfoService = clusterInfoService;
        this.zkManager = zkManager;
    }


    @PutMapping("/{id}/{name}")
    public ResponseEntity<String> savePerson(HttpServletRequest request,
                                             @PathVariable("id") Integer id,
                                             @PathVariable("name") String name) {
        String requestFrom = request.getHeader("request_from");
        String leader = clusterInfoService.getMaster();

        Person person = new Person(id, name);
        // request coming master; broadcast request, save the person
        if (requestFrom != null && !requestFrom.isBlank() && requestFrom.equalsIgnoreCase(leader)) {
            dataStorage.addPerson(person);
            return ResponseEntity.ok("SUCCESS");
        }

        String hostPort = HostUtil.getHostPortOfServer();
        // I'm a leader, I will save Person and broadcast to all followers; else I will forward a request to leader
        if (amILeader()) {
            int successCount = 0;
            List<String> liveNodes = zkManager.getLiveNodes();
            for (String node : liveNodes) {
                if (node.equals(hostPort)) {
                    dataStorage.addPerson(person);
                } else {
                    String url = String.format(SAVE_PERSON_URL_FORMAT, node, id, name);
                    HttpHeaders headers = new HttpHeaders();
                    headers.add("request_from", leader);
                    headers.setContentType(MediaType.APPLICATION_JSON);

                    HttpEntity<String> entity = new HttpEntity<>(headers);
                    restTemplate.exchange(url, HttpMethod.PUT, entity, String.class).getBody();
                }
                successCount++;
            }

            return ResponseEntity.ok(String.format(BROADCAST_RESPONSE_MESSAGE_FORMAT, successCount));
        } else {
            String url = String.format(SAVE_PERSON_URL_FORMAT, leader, id, name);
            HttpHeaders headers = new HttpHeaders();
            headers.add("request_from", hostPort);
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<String> entity = new HttpEntity<>(headers);
            return restTemplate.exchange(url, HttpMethod.PUT, entity, String.class);
        }
    }

    private boolean amILeader() {
        String hostPort = HostUtil.getHostPortOfServer();
        return hostPort.equals(clusterInfoService.getMaster());
    }

    @GetMapping
    public ResponseEntity<List<Person>> getPerson() {
        return ResponseEntity.ok(dataStorage.getPersons());
    }

    @GetMapping("/clusterInfo")
    public ResponseEntity<ClusterInfo> getClusterInfo() {
        return ResponseEntity.ok(clusterInfoService.getClusterInfo());
    }
}
