package ObjectsAI;

import java.io.*;
import java.util.LinkedList;
import java.util.Random;

public class Tasks {
    private int iteration; //number of times random task has been called
    private LinkedList<Character> emergency; //list of all the possible emergency deliveries (not yet given to robot)
    private LinkedList<Character> priority;  //list of all the possible priority deliveries (not yet given to robot)
    private LinkedList<Character> regular;  //list of all the possible regular deliveries (not yet given to robot)
    private Character current_task; //room currently delivering to. '-' is not currently delivering
    private LinkedList<Character> emergency_queue; //list of emergency deliveries to do (received by robot)
    private LinkedList<Character> priority_regular_queue; //list of priority and regular deliveries to do(received by robot)
    private boolean current_emergency; //true if the current delivery is an emergency, false otherwise
    private boolean done; //true when all of the possible deliveries have been given to robot and completed by it

    public Tasks(String task_file) throws IOException {
        emergency = new LinkedList<>();
        priority = new LinkedList<>();
        regular = new LinkedList<>();
        emergency_queue = new LinkedList<>();
        priority_regular_queue = new LinkedList<>();
        loadFromFile(task_file);
        int isEmpty=load_saved_tasks("./src/tasks_info.txt");
        if (isEmpty==1) { //if it returns 1, then the file of saved information was empty; starting from scratch
            current_emergency = false;
            current_task = '-';
            iteration = 0;
            done = false;
        } else {
            deleteFileContents("./src/tasks_info.txt"); //delete contents of the file once loaded
        }
    }


    //updates the necessary fields once a delivery is completed
    public void taskAccomplished() {
        current_task='-';
        current_emergency=false;
        //if all the lists are empty, then all the deliveries have been completed
        if (this.emergency.isEmpty() && this.priority_regular_queue.isEmpty() && this.priority.isEmpty() && this.regular.isEmpty() && this.emergency.isEmpty()){
            this.done=true;
        }

        System.out.println("Delivery Complete");
        //getting a new task
        //case 1: emergency queue is not empty so getting task from here (prioritized over the regular and priority)
        if (!emergency_queue.isEmpty()){
            current_task=emergency_queue.removeFirst();
            current_emergency=true;
        } //task from regular and priority queue to pick if the emergency queue is empty
        else if (emergency_queue.isEmpty() && !priority_regular_queue.isEmpty()) {
            current_task=priority_regular_queue.removeFirst();
        }

    }

    public void displayRobotDeliveryInfo(){
        if (this.current_task!='-') {
            System.out.println("Currently delivering to room: " + this.current_task);
            if (this.current_emergency == true) {
                System.out.println("This delivery is an emergency");
            } else {
                System.out.println("The delivery is not urgent.");
            }
        } else {
            System.out.println("No current delivery to do.");
        }
    }

    //from the lists of all possibles deliveries, randomly choses one (or none) to ask from robot
    //this chosen task is not necessarily the task that the robot is currently doing, it is just
    //another request to the robot.
    public int randomTask() {
        //if this is the first time calling this method, generate no task  to give robot time to process current states
        if (iteration==0) {iteration+=1; return 0;}

        iteration++;

        //random integer generated. depending on the value, randomTask will generate: no task, or a regular task, or
        //a priority task, or an emergency task
        Random value = new Random();
        int task_type = value.nextInt(16);
        if (task_type >= 0 && task_type <= 6) {
            //if random value between 0 and 6, no new task requested
        } else if (task_type >= 7 && task_type <= 10) { //if random value between 7 and 10, regular task requested
            if (regular.size()>=1) { //regular task can only be requested as long as they have not all been accomplished
                int list_size = regular.size();
                int task_index = value.nextInt(list_size);
                char task = regular.remove(task_index);
                priority_regular_queue.add(task);
            }
        } else if (task_type >= 11 && task_type <= 14) { //if random value between 11 and 14, priority task requested
            if (priority.size()>=1) { //can only be requested as long as they have not all been accomplished
                int list_size = priority.size();
                int task_index = value.nextInt(list_size);
                char task = priority.remove(task_index);
                priority_regular_queue.addFirst(task);
            }
        } else { //if random value between 15 and 16, emergency task requested
            if (emergency.size()>=1) { //can only be requested as long as they have not all been accomplished
                int list_size = emergency.size();
                int task_index = value.nextInt(list_size);
                char task = emergency.remove(task_index);
                emergency_queue.add(task);
            }
        }
        //now the robot may decide to currently focus on another task if necessary

        //case:no current task.
        if (current_task=='-'){
            //emergency task to pick
            if (!emergency_queue.isEmpty()){
                current_task=emergency_queue.removeFirst();
                current_emergency=true;
            } //task from regular and priority queue to pick
            else if (emergency_queue.isEmpty() && !priority_regular_queue.isEmpty()) {
                current_task=priority_regular_queue.removeFirst();
                current_emergency=false;
            }//no task to pick
            else if (emergency_queue.isEmpty() && priority_regular_queue.isEmpty()) {
                current_emergency=false;
            }
        } //case: current task not an emergency, but have an emergency
        else if (current_task!=-1 && current_emergency==false && !emergency_queue.isEmpty()){
            priority_regular_queue.addFirst(current_task);
            current_task=emergency_queue.removeFirst();
            current_emergency=true;
        }
        return current_task;
    }


//file related methods and their helpers ------------------------------------------------------------------------

    //loads the possible tasks from a file into the corresponding lists (emergency, priority or regular)
    public void loadFromFile(String tasksfile) throws IOException {
        BufferedReader reader = null;
        try {
            reader = new BufferedReader(new FileReader(tasksfile));
            String line;
            while ((line = reader.readLine()) != null) {
                char taskType = line.charAt(0);
                char taskValue = line.charAt(2);

                switch (taskType) {
                    case 'E':
                        this.emergency.add(taskValue);
                        break;
                    case 'P':
                        this.priority.add(taskValue);
                        break;
                    case 'R':
                        this.regular.add(taskValue);
                        break;
                }
            }
        } finally {
            if (reader != null) {
                reader.close();
            }
        }
    }

    //loads the possible tasks to a file from the corresponding lists (emergency, priority or regular)
    public void loadToFile(String tasksfile) throws IOException {
        BufferedWriter writer = null;
        try {
            writer = new BufferedWriter(new FileWriter(tasksfile));

            for (Character value : this.emergency) {
                writer.write("E: " + value);
                writer.newLine();
            }

            for (Character value : this.priority) {
                writer.write("P: " + value);
                writer.newLine();
            }

            for (Character value : this.regular) {
                writer.write("R: " + value);
                writer.newLine();
            }

        } finally {
            if (writer != null) {
                writer.close();
            }
        }
    }

    //saving information related to the state of current tasks into a file
    public void save_tasks(String filename) {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(filename))) {
            writer.write("iteration: " + this.iteration);
            writer.newLine();
            writer.write("current_task: " + this.current_task);
            writer.newLine();
            writer.write("emergency_queue: " + this.emergency_queue.toString());
            writer.newLine();
            writer.write("priority_regular_queue: " + this.priority_regular_queue.toString());
            writer.newLine();
            writer.write("current_emergency: " + this.current_emergency);
            writer.newLine();
            writer.write("done: " + this.done);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    //retrieving information related to the state of current tasks from a file into the appropriate fields
    public int load_saved_tasks(String filename) {
        int empty_file = 1;

        try (BufferedReader reader = new BufferedReader(new FileReader(filename))) {
            String line;
            while ((line = reader.readLine()) != null) {
                empty_file = 0; //if empty_file==0, then the file is not empty

                String[] parts = line.split(": ");
                if (parts.length == 2) {
                    String fieldName = parts[0];
                    String fieldValue = parts[1];

                    switch (fieldName) {
                        case "iteration":
                            this.iteration = Integer.parseInt(fieldValue);
                            break;
                        case "current_task":
                            this.current_task = fieldValue.charAt(0);
                            break;
                        case "emergency_queue":
                            //need to parse first since it is a queue
                            this.emergency_queue = queue_tasks(fieldValue);
                            break;
                        case "priority_regular_queue":
                            //need to parse first since it is a queue
                            this.priority_regular_queue = queue_tasks(fieldValue);
                            break;
                        case "current_emergency":
                            this.current_emergency = Boolean.parseBoolean(fieldValue);
                            break;
                        case "done":
                            this.done = Boolean.parseBoolean(fieldValue);
                            break;
                    }
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }

        return empty_file;
    }

    //helper function. it takes as input a string and parses it into items. here the items are characters.
    //then returns the list of items.
    private LinkedList<Character> queue_tasks(String tasks_queue) {
        LinkedList<Character> queue = new LinkedList<>();

        //lengths needs to be >2 since to store them in the file, the queues were previously converted
        //into a string using toString. therefore, the queue in string format starts with [ and ends with ].
        //if there are no elemments inside of it, it has length 2
        if (tasks_queue.length() > 2) {
            String elements_no_brackets= tasks_queue.substring(1, tasks_queue.length() - 1); //without the square brackets
            String[] elements = elements_no_brackets.split(", ");
            for (String element : elements) {
                if (element.length() > 0) {
                    queue.add(element.charAt(0));
                }
            }
        }

        return queue;
    }

    public void deleteFileContents(String filename) {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(filename))) {
        } catch (IOException e) {
        }
    }

    //getters---------------------------------------------------------------------------------------------------

    public LinkedList<Character> getEmergencyQueue() {
        return emergency_queue;
    }

    public LinkedList<Character> getPriorityRegularQueue() {
        return priority_regular_queue;
    }

    public boolean isCurrentEmergency() {
        return current_emergency;
    }

    public char getDeliveryRoom() {
        return current_task;
    }

    public boolean isitdone(){
        return done;
    }


    public void print() {
        System.out.println("Iteration: " + this.iteration);
        System.out.println("Emergency Deliveries: " + this.emergency);
        System.out.println("Priority Deliveries: " + this.priority);
        System.out.println("Regular Deliveries: " + this.regular);
        System.out.println("Current Delivery Room: " + this.current_task);
        System.out.println("Emergency Queue: " + this.emergency_queue);
        System.out.println("Priority/Regular Queue: " + this.priority_regular_queue);
        System.out.println("Current Delivery is Emergency: " + this.current_emergency);
        System.out.println("All Deliveries Completed: " + this.done);
    }




}

