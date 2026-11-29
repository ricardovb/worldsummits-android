package worldsummits.ramLabs.namespace;

class Order {

    private String orderId;
    private String orderName;
    private String orderStatus;
    private int icon;
    public boolean IsAvaliable;
    public boolean IsActive;
    public boolean IsUploaded;

    public String getOrderId() {
        return orderId;
    }

    public void setOrderId(String orderId) {
        this.orderId = orderId;
    }

    public String getOrderName() {
        return orderName;
    }

    public void setOrderName(String orderName) {
        this.orderName = orderName;
    }

    public String getOrderStatus() {
        return orderStatus;
    }

    public void setOrderStatus(String orderStatus) {
        this.orderStatus = orderStatus;
    }

    public int getIcon() {
        return icon;
    }

    public void setIcon(int icon) {
        this.icon = icon;
    }
}