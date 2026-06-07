package np.zk.example.zk;

import np.zk.example.configproperties.ZKConfigProperties;
import np.zk.example.util.StringSerializer;
import org.I0Itec.zkclient.IZkChildListener;
import org.I0Itec.zkclient.IZkStateListener;
import org.I0Itec.zkclient.ZkClient;
import org.I0Itec.zkclient.exception.ZkNodeExistsException;
import org.apache.zookeeper.CreateMode;
import org.apache.zookeeper.ZooDefs;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ZKManagerImpl implements ZKManager {

    private static final Logger LOG = LoggerFactory.getLogger(ZKManagerImpl.class);

    private final ZkClient zkClient;

    public ZKManagerImpl(ZKConfigProperties zkConfigProperties) {
        this.zkClient = new ZkClient(
                zkConfigProperties.url(),
                zkConfigProperties.sessionTimeoutInMillis(),
                zkConfigProperties.connectionTimeoutInMillis(),
                new StringSerializer()
        );
    }

    public void closeConnection() {
        zkClient.close();
    }

    @Override
    public String getLeaderNodeData() {
        // null if path does not exist
        return zkClient.readData(Constants.ELECTION_MASTER, true);
    }

    @Override
    public void electForMaster() {
        if (!zkClient.exists(Constants.ELECTION_NODE)) {
            zkClient.create(Constants.ELECTION_NODE, "election node", CreateMode.PERSISTENT);
        }

        try {
            zkClient.create(Constants.ELECTION_MASTER, "", ZooDefs.Ids.OPEN_ACL_UNSAFE, CreateMode.EPHEMERAL);
        } catch (ZkNodeExistsException e) {
            LOG.warn("Leader node already exists", e);
        }
    }

    @Override
    public boolean masterExists() {
        return zkClient.exists(Constants.ELECTION_MASTER);
    }

    @Override
    public void addToLiveNodes(String nodeName, String data) {
        if (!zkClient.exists(Constants.LIVE_NODES)) {
            zkClient.create(Constants.LIVE_NODES, "all live nodes are displayed here", CreateMode.PERSISTENT);
        }

        String liveNodePath = String.format("%s/%s", Constants.LIVE_NODES, nodeName);
        if (zkClient.exists(liveNodePath)) {
            LOG.info("Node is already alive, i.e. znode exists at path {}", liveNodePath);
            return;
        }

        zkClient.create(liveNodePath, data, ZooDefs.Ids.OPEN_ACL_UNSAFE, CreateMode.EPHEMERAL);
    }

    @Override
    public List<String> getLiveNodes() {
        if (!zkClient.exists(Constants.LIVE_NODES)) {
            throw new RuntimeException(
                    String.format("Live nodes node %s does not exist", Constants.LIVE_NODES)
            );
        }

        return zkClient.getChildren(Constants.LIVE_NODES);
    }

    @Override
    public void addToAllNodes(String nodeName, String data) {
        if (!zkClient.exists(Constants.ALL_NODES)) {
            zkClient.create(Constants.ALL_NODES, "all nodes are displayed here", CreateMode.PERSISTENT);
        }

        String allNodePath = String.format("%s/%s", Constants.ALL_NODES, nodeName);
        if (zkClient.exists(allNodePath)) {
            LOG.info("Node is already alive, i.e. znode exists at path {}", allNodePath);
            return;
        }

        zkClient.create(allNodePath, data, ZooDefs.Ids.OPEN_ACL_UNSAFE, CreateMode.PERSISTENT);
    }

    @Override
    public List<String> getAllNodes() {
        if (!zkClient.exists(Constants.ALL_NODES)) {
            throw new RuntimeException(
                    String.format("All nodes node %s does not exist", Constants.ALL_NODES)
            );
        }

        return zkClient.getChildren(Constants.ALL_NODES);
    }

    @Override
    public void deleteNodeFromCluster(String path) {
        zkClient.delete(String.format("%s/%s", Constants.ALL_NODES, path));
        zkClient.delete(String.format("%s/%s", Constants.LIVE_NODES, path));
    }

    @Override
    public void createAllParentNodes() {
        if (!zkClient.exists(Constants.ALL_NODES)) {
            zkClient.create(Constants.ALL_NODES, "all nodes are displayed here", CreateMode.PERSISTENT);
        }

        if (!zkClient.exists(Constants.LIVE_NODES)) {
            zkClient.create(Constants.LIVE_NODES, "live nodes are displayed here", CreateMode.PERSISTENT);
        }

        if (!zkClient.exists(Constants.ELECTION_NODE)) {
            zkClient.create(Constants.ELECTION_NODE, "election node", CreateMode.PERSISTENT);
        }
    }

    @Override
    public String getLeaderNodeData2() {
        if (!zkClient.exists(Constants.ELECTION_NODE_2)) {
            throw new RuntimeException(
                    String.format("Election node %s does not exist", Constants.ELECTION_NODE_2)
            );
        }

        List<String> children = zkClient.getChildren(Constants.ELECTION_NODE_2);
        String leaderNode = children.stream()
                .sorted()
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Leader not set"));
        return String.format("%s/%s", Constants.ELECTION_NODE_2, leaderNode);
    }

    @Override
    public String getZNodeData(String path) {
        return zkClient.readData(path, null);
    }

    @Override
    public void createNodeInElectionZNode(String data) {
        if (!zkClient.exists(Constants.ELECTION_NODE_2)) {
            zkClient.create(Constants.ELECTION_NODE_2, "election node", CreateMode.PERSISTENT);
        }

        zkClient.create(Constants.ELECTION_NODE_2 + "/node", data, CreateMode.EPHEMERAL_SEQUENTIAL);
    }

    @Override
    public void registerChildrenChangeWatcher(String path, IZkChildListener iZkChildListener) {
        zkClient.subscribeChildChanges(path, iZkChildListener);
    }

    @Override
    public void registerZkSessionStateListener(IZkStateListener iZkStateListener) {
        zkClient.subscribeStateChanges(iZkStateListener);
    }
}
