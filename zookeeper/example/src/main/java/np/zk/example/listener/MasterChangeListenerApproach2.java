package np.zk.example.listener;

import np.zk.example.cluster.ClusterInfoService;
import np.zk.example.zk.Constants;
import np.zk.example.zk.ZKManager;
import org.I0Itec.zkclient.IZkChildListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

@Component
@ConditionalOnProperty(name = "leader.algorithm", havingValue = "2")
public class MasterChangeListenerApproach2 implements IZkChildListener {

    private static final Logger LOG = LoggerFactory.getLogger(IZkChildListener.class);

    private final ClusterInfoService clusterInfoService;
    private final ZKManager zkManager;

    public MasterChangeListenerApproach2(ClusterInfoService clusterInfoService, ZKManager zkManager) {
        this.clusterInfoService = clusterInfoService;
        this.zkManager = zkManager;
    }

    /**
     * listens for deletion of sequential ephemeral znode "master" under /election znode and updates the
     * cluster info
     *
     * @param path     on which path to listen
     * @param children children after change
     */
    @Override
    public void handleChildChange(String path, List<String> children) throws Exception {
        LOG.info("Handle child change on /election");
        if (children.isEmpty()) {
            throw new RuntimeException("No node exists to elect a new master");
        } else {
            // get the smallest node by sequence
            Collections.sort(children);
            String newMasterNode = children.get(0);
            String newMaster = zkManager.getZNodeData(String.format("%s/%s", Constants.ELECTION_NODE_2, newMasterNode));
            clusterInfoService.setMaster(newMaster);
        }
    }
}
