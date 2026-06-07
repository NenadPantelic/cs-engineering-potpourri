package np.zk.example.model;

import java.util.List;

public class ClusterInfo {
    private String master;
    private List<String> allNodes;
    private List<String> liveNodes;

    public ClusterInfo(String master, List<String> allNodes, List<String> liveNodes) {
        this.master = master;
        this.allNodes = allNodes;
        this.liveNodes = liveNodes;
    }

    public String getMaster() {
        return master;
    }

    public void setMaster(String master) {
        this.master = master;
    }

    public List<String> getAllNodes() {
        return allNodes;
    }

    public void setAllNodes(List<String> allNodes) {
        this.allNodes = allNodes;
    }

    public List<String> getLiveNodes() {
        return liveNodes;
    }

    public void setLiveNodes(List<String> liveNodes) {
        this.liveNodes = liveNodes;
    }
}
