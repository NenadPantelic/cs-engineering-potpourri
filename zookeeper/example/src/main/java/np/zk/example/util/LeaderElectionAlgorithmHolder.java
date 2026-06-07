package np.zk.example.util;

import np.zk.example.model.LeaderElectionAlgorithm;

public class LeaderElectionAlgorithmHolder {

    private static final LeaderElectionAlgorithm leaderElectionAlgorithm;

    static {
        String leaderElectionAlgo = System.getProperty("leader.algorithm");
        leaderElectionAlgorithm = leaderElectionAlgo == null || leaderElectionAlgo.isEmpty() ?
                LeaderElectionAlgorithm.SEQUENTIAL : LeaderElectionAlgorithm.FIRST_ELECTED;
    }

    public static LeaderElectionAlgorithm get() {
        return leaderElectionAlgorithm;
    }
}
