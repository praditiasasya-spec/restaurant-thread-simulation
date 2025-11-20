import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.locks.ReentrantLock;

// ==== MODEL PESANAN ====
class Order {
    int id;
    List<String> items;
    int total;
    String status;

    public Order(int id, List<String> items, Map<String, Integer> menu) {
        this.id = id;
        this.items = items;
        this.total = items.stream().mapToInt(menu::get).sum();
        this.status = "NEW";
    }

    @Override
    public String toString() {
        return "Order{id=" + id + ", items=" + items + ", total=" + total + ", status=" + status + "}";
    }
}

// ==== THREAD PELAYAN ====
class Waiter implements Runnable {
    private BlockingQueue<Order> orderQueue;
    private BlockingQueue<Order> readyQueue;
    private BlockingQueue<Order> paymentQueue;
    private Map<String, Integer> menu;
    private int numCustomers;

    public Waiter(BlockingQueue<Order> orderQueue, BlockingQueue<Order> readyQueue,
                  BlockingQueue<Order> paymentQueue, Map<String, Integer> menu, int numCustomers) {
        this.orderQueue = orderQueue;
        this.readyQueue = readyQueue;
        this.paymentQueue = paymentQueue;
        this.menu = menu;
        this.numCustomers = numCustomers;
    }

    @Override
    public void run() {
        Random rand = new Random();

        // Pelanggan memesan
        for (int i = 1; i <= numCustomers; i++) {
            List<String> items = new ArrayList<>(menu.keySet());
            Collections.shuffle(items);
            items = items.subList(0, rand.nextInt(3) + 1);

            Order o = new Order(i, items, menu);
            o.status = "QUEUED";

            System.out.println("[Waiter] Customer " + i + " memesan: " + o.items);
            try {
                orderQueue.put(o);
            } catch (Exception e) {}

            try { Thread.sleep(300); } catch (Exception e) {}
        }

        System.out.println("[Waiter] Semua pesanan sudah dibuat. Menunggu makanan...");

        // Ambil makanan matang dan antar
        int delivered = 0;
        while (delivered < numCustomers) {
            try {
                Order ready = readyQueue.take();
                ready.status = "DELIVERED";
                System.out.println("[Waiter] Mengantar " + ready);
                paymentQueue.put(ready);
                delivered++;
            } catch (Exception e) {}
        }

        System.out.println("[Waiter] Semua pesanan sudah diantar.");
    }
}

// ==== THREAD KOKI ====
class Chef implements Runnable {
    private BlockingQueue<Order> orderQueue;
    private BlockingQueue<Order> readyQueue;
    private int numCustomers;

    public Chef(BlockingQueue<Order> orderQueue, BlockingQueue<Order> readyQueue, int numCustomers) {
        this.orderQueue = orderQueue;
        this.readyQueue = readyQueue;
        this.numCustomers = numCustomers;
    }

    @Override
    public void run() {
        int cooked = 0;
        Random rand = new Random();

        while (cooked < numCustomers) {
            try {
                Order o = orderQueue.take();
                o.status = "COOKING";
                System.out.println("[Chef] Memasak " + o);

                Thread.sleep((rand.nextInt(3) + 1) * 1000);

                o.status = "READY";
                System.out.println("[Chef] Selesai memasak " + o);

                readyQueue.put(o);
                cooked++;

            } catch (Exception e) {}
        }

        System.out.println("[Chef] Semua pesanan selesai dimasak.");
    }
}

// ==== THREAD KASIR ====
class Cashier implements Runnable {
    private BlockingQueue<Order> paymentQueue;
    private int numCustomers;
    private static int revenue = 0;
    private static ReentrantLock lock = new ReentrantLock();

    public Cashier(BlockingQueue<Order> paymentQueue, int numCustomers) {
        this.paymentQueue = paymentQueue;
        this.numCustomers = numCustomers;
    }

    @Override
    public void run() {
        int processed = 0;

        while (processed < numCustomers) {
            try {
                Order o = paymentQueue.take();

                lock.lock();
                revenue += o.total;
                System.out.println("[Cashier] Menerima pembayaran Order " + o.id +
                        " sebesar " + o.total +
                        " | Total revenue: " + revenue);
                lock.unlock();

                processed++;
                Thread.sleep(500);

            } catch (Exception e) {}
        }

        System.out.println("[Cashier] Semua pembayaran selesai.");
    }
}

// ==== MAIN PROGRAM ====
public class RestaurantSimulation {

    public static void main(String[] args) {

        int NUM_CUSTOMERS = 4;

        Map<String, Integer> menu = new HashMap<>();
        menu.put("Nasi Goreng", 20000);
        menu.put("Mie Ayam Bakso", 35000);
        menu.put("Sate Babi", 25000);
        menu.put("Es Teh", 3000);
        menu.put("Es Jeruk", 5000);

        BlockingQueue<Order> orderQueue = new LinkedBlockingQueue<>();
        BlockingQueue<Order> readyQueue = new LinkedBlockingQueue<>();
        BlockingQueue<Order> paymentQueue = new LinkedBlockingQueue<>();

        Thread waiter = new Thread(new Waiter(orderQueue, readyQueue, paymentQueue, menu, NUM_CUSTOMERS));
        Thread chef = new Thread(new Chef(orderQueue, readyQueue, NUM_CUSTOMERS));
        Thread cashier = new Thread(new Cashier(paymentQueue, NUM_CUSTOMERS));

        waiter.start();
        chef.start();
        cashier.start();

        try {
            waiter.join();
            chef.join();
            cashier.join();
        } catch (Exception e) {}

        System.out.println("\n===== SIMULASI SELESAI =====");
    }
}

