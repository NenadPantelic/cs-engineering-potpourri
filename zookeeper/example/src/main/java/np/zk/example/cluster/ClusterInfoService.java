package np.zk.example.cluster;

import np.zk.example.model.ClusterInfo;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class ClusterInfoService {

    private final ClusterInfo clusterInfo = new ClusterInfo(null, new ArrayList<>(), new ArrayList<>());

    public ClusterInfo getClusterInfo() {
        return clusterInfo;
    }

    public void setMaster(String master) {
        clusterInfo.setMaster(master);
    }

    public String getMaster() {
        return clusterInfo.getMaster();
    }

    public void clearAllNodes() {
        clusterInfo.getAllNodes().clear();
    }

    public void addAllNodes(List<String> nodes) {
        clusterInfo.getAllNodes().addAll(nodes);
    }

    public void clearLiveNodes() {
        clusterInfo.getLiveNodes().clear();
    }

    public void addLiveNodes(List<String> nodes) {
        clusterInfo.getLiveNodes().addAll(nodes);
    }
}
