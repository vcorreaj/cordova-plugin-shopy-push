var exec = require('cordova/exec');

var ShopyPush = {
    checkPermissions: function(successCallback, errorCallback) {
        exec(successCallback, errorCallback, 'ShopyPush', 'checkPermissions', []);
    },

    requestNotificationPermission: function(successCallback, errorCallback) {
        exec(successCallback, errorCallback, 'ShopyPush', 'requestNotificationPermission', []);
    },

    startService: function(successCallback, errorCallback) {
        exec(successCallback, errorCallback, 'ShopyPush', 'startService', []);
    },

    stopService: function(successCallback, errorCallback) {
        exec(successCallback, errorCallback, 'ShopyPush', 'stopService', []);
    },

    getToken: function(successCallback, errorCallback) {
        exec(successCallback, errorCallback, 'ShopyPush', 'getToken', []);
    },

    onMessageReceived: function(callback, errorCallback) {
        exec(callback, errorCallback || null, 'ShopyPush', 'onMessageReceived', []);
    },

    onTokenRefresh: function(callback, errorCallback) {
        exec(callback, errorCallback || null, 'ShopyPush', 'onTokenRefresh', []);
    },

    isServiceRunning: function(successCallback, errorCallback) {
        exec(successCallback, errorCallback, 'ShopyPush', 'isServiceRunning', []);
    },

    clearNotifications: function(successCallback, errorCallback) {
        exec(successCallback || null, errorCallback || null, 'ShopyPush', 'clearNotifications', []);
    },

    openAppSettings: function(successCallback, errorCallback) {
        exec(successCallback, errorCallback, 'ShopyPush', 'openAppSettings', []);
    },

    openNotificationSettings: function(successCallback, errorCallback) {
        exec(successCallback, errorCallback, 'ShopyPush', 'openNotificationSettings', []);
    },

    openBatterySettings: function(successCallback, errorCallback) {
        exec(successCallback, errorCallback, 'ShopyPush', 'openBatterySettings', []);
    }
};

module.exports = ShopyPush;