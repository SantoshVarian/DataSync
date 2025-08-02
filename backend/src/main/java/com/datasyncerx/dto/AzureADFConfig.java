package com.datasyncerx.dto;

/**
 * Azure Data Factory Configuration for environment-specific settings
 */
public class AzureADFConfig {
    private String subscriptionId;
    private String resourceGroupName;
    private String dataFactoryName;

    public AzureADFConfig() {}

    public AzureADFConfig(String subscriptionId, String resourceGroupName, String dataFactoryName) {
        this.subscriptionId = subscriptionId;
        this.resourceGroupName = resourceGroupName;
        this.dataFactoryName = dataFactoryName;
    }

    public String getSubscriptionId() {
        return subscriptionId;
    }

    public void setSubscriptionId(String subscriptionId) {
        this.subscriptionId = subscriptionId;
    }

    public String getResourceGroupName() {
        return resourceGroupName;
    }

    public void setResourceGroupName(String resourceGroupName) {
        this.resourceGroupName = resourceGroupName;
    }

    public String getDataFactoryName() {
        return dataFactoryName;
    }

    public void setDataFactoryName(String dataFactoryName) {
        this.dataFactoryName = dataFactoryName;
    }

    @Override
    public String toString() {
        return "AzureADFConfig{" +
                "subscriptionId='" + subscriptionId + '\'' +
                ", resourceGroupName='" + resourceGroupName + '\'' +
                ", dataFactoryName='" + dataFactoryName + '\'' +
                '}';
    }
}
