package np.zk.example.listener;

import np.zk.example.cluster.ClusterInfoService;
import np.zk.example.cluster.MasterManager;
import np.zk.example.model.LeaderElectionAlgorithm;
import np.zk.example.util.HostUtil;
import np.zk.example.util.LeaderElectionAlgorithmHolder;
import np.zk.example.zk.Constants;
import np.zk.example.zk.ZKManager;
import org.springframework.context.ApplicationListener;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.stereotype.Component;

@Component
public class OnStartupApplicationListener implements ApplicationListener<ContextRefreshedEvent> {

    private final ZKManager zkManager;
    private final MasterManager masterManager;
    private final AllNodesChangeListener allNodesChangeListener;
    private final LiveNodesChangeListener liveNodesChangeListener;
    private ConnectStateChangeListener connectStateChangeListener;
    private MasterChangeListener masterChangeListener;

    private final ClusterInfoService clusterInfoService;

    public OnStartupApplicationListener(ZKManager zkManager,
                                        MasterManager masterManager,
                                        AllNodesChangeListener allNodesChangeListener,
                                        LiveNodesChangeListener liveNodesChangeListener,
                                        ConnectStateChangeListener connectStateChangeListener,
                                        MasterChangeListener masterChangeListener,
                                        ClusterInfoService clusterInfoService) {
        this.zkManager = zkManager;
        this.masterManager = masterManager;
        this.allNodesChangeListener = allNodesChangeListener;
        this.liveNodesChangeListener = liveNodesChangeListener;
        this.connectStateChangeListener = connectStateChangeListener;
        this.masterChangeListener = masterChangeListener;
        this.clusterInfoService = clusterInfoService;
    }

    @Override
    public void onApplicationEvent(ContextRefreshedEvent event) {
        try {
            // /all_nodes, /live_nodes, /election
            zkManager.createAllParentNodes();

            String hostPort = HostUtil.getHostPortOfServer();
            // add this node to all nodes
            zkManager.addToAllNodes(hostPort, "cluster node");
            clusterInfoService.clearAllNodes();
            clusterInfoService.addAllNodes(zkManager.getAllNodes());

            LeaderElectionAlgorithm leaderElectionAlgorithm = LeaderElectionAlgorithmHolder.get();
            String leaderElectionParentPath;
            // set leader
            if (LeaderElectionAlgorithmHolder.get() == LeaderElectionAlgorithm.SEQUENTIAL) {
                zkManager.createNodeInElectionZNode(hostPort);
                clusterInfoService.setMaster(zkManager.getLeaderNodeData2());
                leaderElectionParentPath = Constants.ELECTION_NODE_2;
            } else {
                masterManager.createLeaderNode(hostPort);
                leaderElectionParentPath = Constants.ELECTION_NODE;
            }

            masterManager.syncDataFromMaster();

            // add this node under /lives_nodes to tell others that this node is alive and ready to serve requests
            zkManager.addToLiveNodes(hostPort, "cluster node");
            clusterInfoService.clearLiveNodes();
            clusterInfoService.addLiveNodes(zkManager.getLiveNodes());

            // register a watcher for leader change
            zkManager.registerChildrenChangeWatcher(leaderElectionParentPath, masterChangeListener);
            // watcher for /all_nodes
            zkManager.registerChildrenChangeWatcher(Constants.ALL_NODES, allNodesChangeListener);
            // watcher for /live_nodes
            zkManager.registerChildrenChangeWatcher(Constants.LIVE_NODES, liveNodesChangeListener);
            // watcher for ZK session change
            zkManager.registerZkSessionStateListener(connectStateChangeListener);
        } catch (Exception e) {
            throw new RuntimeException("Startup failed!", e);
        }
    }
}
