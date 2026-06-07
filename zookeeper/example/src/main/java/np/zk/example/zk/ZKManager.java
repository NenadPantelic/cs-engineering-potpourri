package np.zk.example.zk;

import org.I0Itec.zkclient.IZkChildListener;
import org.I0Itec.zkclient.IZkStateListener;

import java.util.List;

public interface ZKManager {

    /**
     * Get the leader node data.
     */
    String getLeaderNodeData();

    /**
     * Elect the leader node.
     */
    void electForMaster();


    /**
     * Check if the master node exists.
     */
    boolean masterExists();

    /**
     * Add a node to a list of live nodes (under a live node ZK node as its parent)
     *
     * @param nodeName name of the node to be created
     * @param data     node content
     */
    void addToLiveNodes(String nodeName, String data);

    /**
     * Get all live nodes.
     */
    List<String> getLiveNodes();

    /**
     * Add a node to a list of all nodes (under a all node ZK node as its parent)
     *
     * @param nodeName name of the node to be created
     * @param data     node content
     */
    void addToAllNodes(String nodeName, String data);

    /**
     * Get all nodes.
     */
    List<String> getAllNodes();

    /**
     * Delete node from all paths (all nodes, live nodes, election nodes).
     *
     * @param path of the node to delete
     */
    void deleteNodeFromCluster(String path);

    /**
     * Create all parent nodes (all nodes, live nodes and election nodes)
     */
    void createAllParentNodes();

    /**
     * Get the leader node data (second implementation).
     */
    String getLeaderNodeData2();

    /**
     * Get the content of a ZK node.
     *
     * @param path path where the node is located
     */
    String getZNodeData(String path);

    /**
     * Create a node under the election ZNode - ephemeral sequential node.
     *
     * @param data content to be stored
     */
    void createNodeInElectionZNode(String data);

    void registerChildrenChangeWatcher(String path, IZkChildListener iZkChildListener);

    void registerZkSessionStateListener(IZkStateListener iZkStateListener);
}
