package np.zk.example.listener;

import np.zk.example.cluster.ClusterInfoService;
import np.zk.example.cluster.MasterManager;
import np.zk.example.model.LeaderElectionAlgorithm;
import np.zk.example.util.HostUtil;
import np.zk.example.util.LeaderElectionAlgorithmHolder;
import np.zk.example.zk.ZKManager;
import org.I0Itec.zkclient.IZkStateListener;
import org.apache.zookeeper.Watcher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class ConnectStateChangeListener implements IZkStateListener {

    private static final Logger LOG = LoggerFactory.getLogger(ConnectStateChangeListener.class);

    private final ZKManager zkManager;
    private final MasterManager masterManager;
    private final ClusterInfoService clusterInfoService;

    public ConnectStateChangeListener(ZKManager zkManager,
                                      MasterManager masterManager,
                                      ClusterInfoService clusterInfoService) {
        this.zkManager = zkManager;
        this.masterManager = masterManager;
        this.clusterInfoService = clusterInfoService;
    }

    @Override
    public void handleStateChanged(Watcher.Event.KeeperState keeperState) throws Exception {
        // 1 - disconnected 2 - expired 3 - SyncConnected
        LOG.info("Stage: {}", keeperState);
    }

    @Override
    public void handleNewSession() throws Exception {
        LOG.info("Connected to ZK");

        // sync data from master
        masterManager.syncDataFromMaster();

        String hostPort = HostUtil.getHostPortOfServer();
        zkManager.addToLiveNodes(hostPort, "cluster node");
        clusterInfoService.clearLiveNodes();
        clusterInfoService.addLiveNodes(zkManager.getLiveNodes());

        // retry creating a znode under /election - needed if we have a single node system (only one instance)
        masterManager.createLeaderNode(hostPort);
    }

    @Override
    public void handleSessionEstablishmentError(Throwable throwable) throws Exception {
        LOG.info("Could not establish a connection");
    }
}
