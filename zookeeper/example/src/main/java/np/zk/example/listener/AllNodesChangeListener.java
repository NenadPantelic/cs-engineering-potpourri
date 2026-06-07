package np.zk.example.listener;

import np.zk.example.cluster.ClusterInfoService;
import org.I0Itec.zkclient.IZkChildListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class AllNodesChangeListener implements IZkChildListener {

    private static final Logger LOG = LoggerFactory.getLogger(IZkChildListener.class);

    private final ClusterInfoService clusterInfoService;

    public AllNodesChangeListener(ClusterInfoService clusterInfoService) {
        this.clusterInfoService = clusterInfoService;
    }

    /**
     * Should be set on /all_nodes to watch the change on that.
     *
     * @param parentPath on which parentPath to listen
     * @param children   children after change
     */
    @Override
    public void handleChildChange(String parentPath, List<String> children) throws Exception {
        LOG.info("Handle child change on /all_nodes");
        clusterInfoService.clearAllNodes();
        clusterInfoService.addAllNodes(children);
    }
}
