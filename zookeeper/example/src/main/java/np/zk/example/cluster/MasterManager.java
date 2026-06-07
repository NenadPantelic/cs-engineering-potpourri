package np.zk.example.cluster;

import np.zk.example.model.LeaderElectionAlgorithm;
import np.zk.example.model.Person;
import np.zk.example.storage.DataStorage;
import np.zk.example.util.HostUtil;
import np.zk.example.util.LeaderElectionAlgorithmHolder;
import np.zk.example.zk.ZKManager;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;

@Service
public class MasterManager {

    private final ClusterInfoService clusterInfoService;
    private final DataStorage dataStorage;
    private final ZKManager zkManager;
    private final RestTemplate restTemplate;

    public MasterManager(ClusterInfoService clusterInfoService,
                         DataStorage dataStorage,
                         ZKManager zkManager,
                         RestTemplate restTemplate) {
        this.clusterInfoService = clusterInfoService;
        this.dataStorage = dataStorage;
        this.zkManager = zkManager;
        this.restTemplate = restTemplate;
    }

    public void syncDataFromMaster() {
        String hostPort = HostUtil.getHostPortOfServer();
        String currentMaster = clusterInfoService.getMaster();

        if (hostPort.equals(currentMaster)) {
            return; // master, no need to sync anything
        }

        String requestUrl = String.format("http://%s/persons", currentMaster);
        List<Person> persons = restTemplate.getForObject(requestUrl, List.class);
        dataStorage.getPersons().clear();
        dataStorage.getPersons().addAll(persons);
    }

    public void createLeaderNode(String hostPort) {
        if (LeaderElectionAlgorithmHolder.get() == LeaderElectionAlgorithm.SEQUENTIAL) {
            zkManager.createNodeInElectionZNode(hostPort);
            clusterInfoService.setMaster(zkManager.getLeaderNodeData());
        } else {
            if (!zkManager.masterExists()) {
                zkManager.electForMaster();
            } else {
                clusterInfoService.setMaster(zkManager.getLeaderNodeData());
            }
        }
    }
}
