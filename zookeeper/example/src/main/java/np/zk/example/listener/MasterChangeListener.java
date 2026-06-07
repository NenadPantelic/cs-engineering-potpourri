package np.zk.example.listener;

import np.zk.example.cluster.ClusterInfoService;
import np.zk.example.zk.ZKManager;
import org.I0Itec.zkclient.IZkChildListener;
import org.I0Itec.zkclient.exception.ZkNodeExistsException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;


import java.util.List;

@Component
@ConditionalOnProperty(name = "leader.algorithm", havingValue = "1")
public class MasterChangeListener implements IZkChildListener {

    private static final Logger LOG = LoggerFactory.getLogger(IZkChildListener.class);

    private final ClusterInfoService clusterInfoService;
    private final ZKManager zkManager;

    public MasterChangeListener(ClusterInfoService clusterInfoService, ZKManager zkManager) {
        this.clusterInfoService = clusterInfoService;
        this.zkManager = zkManager;
    }

    /**
     * listens for creation/deletion of znode "master" under /election znode and updates the
     * cluster info
     *
     * @param path     on which path to listen
     * @param children children after change
     */
    @Override
    public void handleChildChange(String path, List<String> children) throws Exception {
        LOG.info("Handle child change on /election");
        if (children.isEmpty()) {
            LOG.info("Master deleted, recreating master");
            clusterInfoService.setMaster(null);
            try {
                zkManager.electForMaster();
            } catch (ZkNodeExistsException e) {
                LOG.info("Master already created");
            }
        } else {
            String leaderNode = zkManager.getLeaderNodeData();
            LOG.info("Updating master: {}", leaderNode);
            clusterInfoService.setMaster(leaderNode);
        }
    }
}
