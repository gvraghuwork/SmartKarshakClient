package com.SmartKarshak.com.SmartKarshakClient;

import android.os.AsyncTask;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.Socket;
import java.net.UnknownHostException;

public class Client extends AsyncTask<Void, Void, Void> {

	String dstAddress;
	int dstPort;
	String response = "";
	String reqString;
	String destType = "";
	public TaskDelegate delegate;

	Client(String addr, int port, String Req,TaskDelegate delegate) {
		dstAddress = addr;
		dstPort = port;
		reqString = Req;
		this.delegate = delegate;
	}
	Client(String addr, int port, String Req,TaskDelegate delegate, String desttype) {
		dstAddress = addr;
		dstPort = port;
		reqString = Req;
		destType = desttype;
		this.delegate = delegate;
	}
	@Override
	protected Void doInBackground(Void... arg0) {

		Socket socket = null;

		try {
			if(destType.equals("Local"))
				socket = new Socket(dstAddress,dstPort);
			else {
				Inet6Address dest = (Inet6Address) InetAddress.getByName(dstAddress);
				String dest1 = dest.toString();
				socket = new Socket(dest, dstPort);
			}

			ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream(
					1024);
			byte[] buffer = new byte[1024];

			int bytesRead;
			OutputStream outputStream = socket.getOutputStream();
			InputStream inputStream = socket.getInputStream();

			outputStream.write(reqString.getBytes());

			/*
			 * notice: inputStream.read() will block if no data return
			 */
			while ((bytesRead = inputStream.read(buffer)) == -1);
				response = new String(buffer);
		} catch (UnknownHostException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
			response = "UnknownHostException: " + e.toString();
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
			response = "IOException: " + e.toString();
		}
		catch (Exception e)
		{
			response = "Network Error";
		}
		finally {
			if (socket != null) {
				try {
					socket.close();
				} catch (IOException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}
			}
		}
		return null;
	}

	@Override
	protected void onPostExecute(Void result) {
		super.onPostExecute(result);
		delegate.OnStatusUpdate(response);
	}

}
