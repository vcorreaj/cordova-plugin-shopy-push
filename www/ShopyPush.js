var exec = require('cordova/exec');

var ShopyPush = {
    startService: function(successCallback, errorCallback) {
        exec(successCallback, errorCallback, 'ShopyPush', 'startService', []);
    },

    getToken: function(successCallback, errorCallback) {
        exec(successCallback, errorCallback, 'ShopyPush', 'getToken', []);
    },

    onMessageReceived: function(callback) {
        exec(callback, null, 'ShopyPush', 'onMessageReceived', []);
    },

    onTokenRefresh: function(callback) {
        exec(callback, null, 'ShopyPush', 'onTokenRefresh', []);
    },

    isServiceRunning: function(successCallback, errorCallback) {
        exec(successCallback, errorCallback, 'ShopyPush', 'isServiceRunning', []);
    },

    openAppSettings: function(successCallback, errorCallback) {
        exec(successCallback, errorCallback, 'ShopyPush', 'openAppSettings', []);
    }
};

module.exports = ShopyPush;