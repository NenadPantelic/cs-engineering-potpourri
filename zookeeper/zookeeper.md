# Apache Zookeeper

## What is Apache Zookeeper?

- It is a library that enables coordination in distributed systems. Some of the problems it solves:

1. Configuration management - managing application configuration that can be shared across servers in a cluster. The idea is to maintain any configuration in a centralized place, so that all servers will see any change in configuration files/data

2. Leader election - electing a leader in a multi-node cluster. You might need a leader to maintain a single point for an update request or distibuting tasks from leader to worker nodes

3. Locks in distributed systems - distributed locks enables different systems to operate on a shared resource in a mutually exclusive way. Think of an example where you want to write to a shared file or any shared data. Before updating the shared resource, each server will acquire a lock and release it after the update.

4. Manage cluster membership - maintain and detect if any server leaves or joins a cluster and store other complex information of a cluster

- Zookeeper solves these problems using its tree structure file system called **znodes**, somewhat similar to Unix file system.

### Key Znode features

1. Znodes can store data and have children Znode at the same time
2. It can store information like the current version of data changes in Znode, transaction Id of the latest transaction performed on the Znode.
3. Each znode can have its access control list(ACL), like the permissions in Unix file systems. Zookeeper supports: `create`, `read`, `write`, `delete`, `admin(set/edit permissions)` permissions.
4. Znodes ACL supports username/password-based authentication on individual znodes too.
5. _Clients can set a watch on these Znodes and get notified if any changes occur in these znodes. These changes/events could be a change in znodes data, change in any of znodes children, new child Znode creation or if any child Znode is deleted under the znode on which watch is set._

## Zookeeper operations

1. `create` - create a znode in a specified path
2. `delete` - delete a znode from a specified path
3. `getData` - get data associated with a znode
4. `getChildren` - get list of child nodes for a specified znode path
5. `exists` - tells if znode exists in specified path
6. `setData` - set the data of a znode
7. `getACL` - get znode's permissions
8. `setACL` - set permission to znode

## Zookeeper CLI

- Create a persistent node: `create /cluster/node001 "This is node 1"`
- Create an ephemeral node: `create -e /cluster/node002 "This is node 2"`
- Create an ephemeral sequential node: `create -e -s /cluster/node "This is node 3"` -> `node0000000003` (it will add a counting suffix)

- Get data: `get /cluster/node001`

- Create two nodes:
  - `create /test_node/node001 "This is node 1"`
  - `create /test_node/node002 "This is node 2"`
- List nodes: `ls /test_node` -> [node002, node001]
- Deleting a node: `delete /test_node/node001`
- Get ACL: `getAcl /test_node` - get permissions of `/test_node`

## Znode types

1. **Persistent node** - once created, they are stored permanently; they have to be deleted manually. If no flag is provided, these nodes are created by default.

2. **Ephemeral node** - these nodes are deleted automatically by the Zookeeper. ZK client creates them and once the session is ended, the node is deleted. ZK client once connected to server maintains a session which is checked with heartbeats - if ZK server does not see any ping requests from a client for a period of configured session timeout, ZK considers the client as dead and deletes the client session and ephemeral Znodes created by that client. Use case: if we want to maintain a list of active nodes in the cluster, every server can create an ephemeral node under `/live_servers`. Once the node is dead, its node will be removed, meaning the server is not alive anymore; if other nodes are watching that node, they will get notified that one of the servers has died.

3. **Ephemeral sequential node** - these are ephemeral nodes whose name contain a suffix added by the Zookeeper itself. If an ephemeral sibling Znode of the same type is already created, the new node will get a higher suffix making a unique name. This type of node is created using `-e -s` flag. Let’s say, we want to create two ephemeral sequential Znodes "child_nodeA" and "child_nodeB" inside "test_znode" parent Znode. It will attach sequence numbers `"0000000000"` and `"0000000001"` as the suffix.
   This type of node can be used in the leader election algorithm. Let's say that we have a `/leader` path and every and that every node creates an ephemeral sequential node under that path. We can consider a node with the lowest suffix as the leader. If the leader goes down, its ephemeral node gets deleted and the server with the next lowest suffix will be elected as the new leader, ZK server notifies clients about the leader change.

4. **Persistent sequential node** - this is a peristent node with a sequence number attached to its name as a suffix. What's the use of this type of the node?

## Leader election

### Algorithm 1

1. A client(any server belonging to the cluster) creates a persistent znode **/election** in Zookeeper.
2. All clients add a watch to **/election** znode and listen to any children znode deletion or addition under **/election** znode.
3. Now each server joining the cluster will try to create an ephemeral znode **/leader** under node **/election** with data as hostname, ex: `node1.domain.com`  
   Since multiple servers in the cluster will try to create znode with the same name(**/leader**), only one will succeed, and that server will be considered as a leader.
4. Once all servers in the cluster complete the above step, they will call `getChildren("/election")` and get the data(hostname) associated with child znode `"/leader"`, which will give the leader’s hostname.
5. At any point, if the leader server goes down, Zookeeper will kill the session for that server after the specified session timeout. In the process, it will delete the node **/leader** as it was created by the leader server and is an ephemeral node and then Zookeeper will notify all the servers that have set the watch on **/election** znode, as one of the children has been deleted.
6. Once all server gets notified that the leader is dead or leader’s znode(**/leader**) is deleted, they will retry creating `"/leader"` znode and again only one server will succeed, making it a new leader.
7. Once the **/leader** node is created with the hostname as the data part of the znode, the zookeeper will again notify all servers (as we have set the watch in step 2).
8. All servers will call `getChildren()` on `"/election"` and update the new leader in their memory.

The problem with the above approach is, each time /leader node is deleted, Zookeeper will send the notification to all servers and all servers will try to write to the zookeeper to become a new leader at the same time creating a **herd effect**. If we have a large number of servers, this approach would not be the right idea. Ways to avoid, herd effect could be:
(i) by restricting the number of servers that take part in the election and allow only a few servers to update **/election** znode
OR
(ii) by using sequential znode, which I will explain in the next approach.

### Algorithm 2 - Using Ephemeral Sequential Znode

1, A client(any server belonging to the cluster) creates a persistent znode **/election**. 2. All clients add a watch to **/election** znode and listen to any children znode deletion or addition under **/election** znode. 3. Now each server joining the cluster will try to create an ephemeral sequential znode **/leader-<sequential number>** under node **/election** with data as hostname, ex: `node1.domain.com`
Let’s say three servers in a cluster created znodes under **/election**, then the znode names would be:
**/election/leader-00000001**
**/election/leader-00000002**
**/election/leader-00000003**
Znode with least sequence number will be automatically considered as the leader.

4. Once all server completes the creation of znode under **/election**, they will perform `getChildren("/election")` and get the data(hostname) associated with least sequenced child node **"/election/leader-00000001"**, which will give the leader hostname.
5. At any point, if the current leader server goes down, Zookeeper will kill the session for that server after the specified session timeout. In the process, it will delete the node **"/election/leader-00000001"** as it was created by the leader server and is an ephemeral node and then Zookeeper will send a notification to all the servers that was watching znode **/election**.
6. Once all server gets the leader’s znode-delete notification, they again fetch all children under **/election** znode and get the data associated with the child znode that has the least sequence number(**/election/leader-00000002**) and store that as the new leader in its own memory.

In this approach, we saw, if an existing leader dies, the servers are not sending an extra write request to the zookeeper to become the leader, leading to reduce network traffic.
But, even with this approach, we will face some degree of herd effect we talked about in the previous approach. When the leader server dies, a notification is sent to all servers in the cluster, creating a herd effect.
But, this is a design call that you need to take. Use approach 1 or 2, if you need all servers in your cluster to store the current leader’s hostname for its purpose.
If you do not want to store current leader information in each server/follower and only the leader needs to know if he is the current leader to do leader specific tasks. You can further simplify the leader election process, which we will discuss in approach 3.

### Algorithm 3 - Using Ephemeral Sequential Znode but notify only one server in the event of a leader going down.

1. Create a persistent znode **/election**.
2. Now each server joining the cluster will try to create an ephemeral sequential znode **/leader-<sequential number>** under node /election with data as hostname, ex: `node1.domain.com`
   Let’s say three servers in a cluster created znodes under **/election**, then the znode names would be:
   **/election/leader-00000001**
   **/election/leader-00000002**
   **/election/leader-00000003**
   Znode with the least sequence number will be automatically considered as a leader.
3. Here we will not set the watch on whole **/election** znode for any children change(add/delete child znode), instead, each server in the cluster will set watch on child znode with one less sequence.
   The idea is if a leader goes down only the next candidate who would become a leader should get the notification.
   So, in our example:

- The server that created the znode **/election/leader-00000001** will have no watch set.
  -The server that created the znode **/election/leader-00000002** will watch for deletion of znode **/election/leader-00000001**
  -The server that created the znode **/election/leader-00000003** will watch for deletion of znode **/election/leader-00000002**

4. Then, if the current leader goes down, zookeeper will delete the node **/election/leader-00000001** and send the notification to only the next leader i.e. the server that created node **/election/leader-00000002**
   That’s all on leader election logic. These are simple algorithms. There could be a situation when you want only those servers to take part in a leader election that has the latest data if you are creating a distributed database.
   In that case, you might want to create one more node that keeps this information, and in the event of the leader going down, only those servers that have the latest data can take part in an election.

Q: Normally, if write request arrives from the client to any servers in the clusters, so the server (who is not a leader) will look up the leader and forward the request to the leader server to make the change and broadcast. So, in this third approach, follower-servers not having the leader details since they did get notification from zookeeper. Can you please explain?

A: There are multiple ways to solve this.

1. Maintain gossiping between servers so they can update any 2–3 nodes about the new leader and propagate further to all nodes.
2. Make a client that always keeps track of leader and watches zookeeper node **/election**. Many distributed systems today have their own client who talks to Zookeeper. Like Solr-Client, Kafka Client. That way writes always land to the leader. I haven’t seen any system using this approach but that’s one way to do it.

## Distributed locks

Suppose we have “n” servers trying to update a shared resource simultaneously, say a shared file. If we do not write these files in a mutually exclusive way, it may lead to data inconsistencies in the shared file.

We will manipulate operations on znode to implement a distributed lock, so that, different servers can acquire this lock and perform a task.

The algorithm for managing distributed locks is the same as the leader election with a slight change.

1. Instead of the **/election** parent node, we will use **/lock** as the parent node.
2. The rest of the steps will remain the same as in the leader election algorithm. Any server which is considered a leader is analogous to the server acquiring the lock.
3. The only difference is, once the server acquires the lock, the server will perform its task and then call the delete operation on the child znode it has created so that the next server can acquire lock upon delete notification from zookeeper and perform the task.

## Group Membership/Managing Cluster state

In Zookeeper it is pretty simple to maintain group membership info using persistent and ephemeral znodes. I will talk about a simple case where you want to maintain information about all servers in a cluster and what servers are currently alive.
We will use a persistent znode to keep track of all the servers that join the cluster and the zookeeper’s ability to delete ephemeral znodes upon client session termination will come in handy in maintaining the list of active/live servers.

1. Create a parent znode **/all_nodes**, this znode will be used to store any server that connects to the cluster.
2. Create a parent znode **/live_nodes**, this znode will be used to store only the live nodes in the cluster and will store ephemeral child znodes. If any server crashes or goes down, the respective child ephemeral znode will be deleted.
3. Any server connecting to the cluster will create a new persistent znode under **/all_nodes** say **/node1.domain.com**. Let’s say another two-node joins the cluster. Then the znode structure will look like this:
   **/all_nodes/node1.domain.com**
   **/all_nodes/node2.domain.com**
   **/all_nodes/node3.domain.com**
   You can store any information specific to the node in znode’s data
4. Any server connecting to the cluster will create a new ephemeral znode under **/live_nodes** say **/node1.domain.com**. Let’s say another two-node joins the cluster. Then the znode structure will look like this:
   **/live_nodes/node1.domain.com**
   **/live_nodes/node2.domain.com**
   **/live_nodes/node3.domain.com**
5. Add a watch for any change in children of **/all_nodes**. If any server is added or deleted to/from the cluster, all server in the cluster needs to be notified.
6. Add a watch for any change in children of **/live_nodes**. This way all servers will be notified if any server in the cluster goes down or comes alive.
   ![](images/leader_follower_zk.webp)

## Leader-follower example

- odd number of nodes

![](images/leader_follower_zk.webp)

- Diagram explanation:

1. Three Spring Boot apps running on ports 8081, 8082, 8083 and is used as a database that stores `Person` entities
2. Each Spring Boot server connects to a standalone ZK server during startup passed as VM argument (`-Dzk.url=localhost:2181`)
3. Each Spring Boot app will maintain and store the cluster info in its memory. Cluster info holds info about current servers, the current leader of the cluster and all nodes of this cluster
4. We will have 3 endpoints:

- GET Person data
- GET cluster info
- PUT save Person

5. Any Person PUT request will go to Leader and it will then broadcast the update request to all live servers/followers
6. Any server coming up after being dead will sync Person data from the leader

- Running a single ZK node:

```
docker run --name zookeeper-node -p 2181:2181 --restart always -d zookeeper:3.8.6
```

![](images/zk_nodes.webp)

### Distributed systems cluster quorum

- Zookeeper runs in two modes: standalone and quorum
- Quorum is a minimal number of ZK nodes needed for a cluster to operate normally
- any updateq request is considered safe it is written to the minimum number of nodes, i.e. quorum
- ZK cluster will still be up & running, even if there are node failures as long as it can form a quorum (has a number of nodes equal or greater than a quorum size)
- quorum = n/2 + 1 (n - total nodes in a cluster)

### Why n/2+1?

![](images/split_brain_quorum.webp)

- let's say we have 5 nodes in a cluster in two data centers - DC 1 (Server 1, Server 2 & Server 3) and DC 2 (Server 4 and Server 5)
- assume the quorum size is 2. Assume further that there is a network failure/partition. Then both centres will be able to form a quorum of size 2 and act as independent clusters accepting client writes. With that we would get data inconsistencies between them and data discrepancies because servers are not able to communicate from one data center to another.
- This leads to a common problem called **"split-brain"** - two or more subsets of the cluster function independently
- quorum size n/2+1 ensures that we do not have this problem and that we can always achieve the majority consensus. Hence, for the above example, quorum size would be 3. So, servers from DC 2 cannot form a quorum/independent cluster and hence cannot accept any write requests.

### Why not having a cluster with even number of nodes and a rule of quorum n/2+1?

- Imagine we have 5 nodes -
  - quorum = 3
  - can tolerate at most n - quorum nodes to be down = 2
- Imagine we have 6 nodes
  - quorum = 4
  - can tolerate at most n - quorum nodes to be down = 2
- metrics are the same, with even number of nodes, we just have one extra node to manage without any concrete advantage

#### How to run demo?

`java -Dserver.port=8081 -Dzk.url=localhost:2181 -Dleader.algorithm=2 -jar target/zookeeper-demo-1.0-SNAPSHOT.jar`
