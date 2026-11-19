import socket, ssl, subprocess, tempfile, time, pathlib, json
root=pathlib.Path(r'C:\Users\Minh\AppData\Local\Temp\chatserver-review-78-dff35db')
java=r'C:\Users\Minh\AppData\Local\Temp\chatserver-test-jdk21\jdk-21.0.13+9\bin\java.exe'
cp=str(root/'review-bin21')+';'+str(root/'src/main/resources')
for tls in (False, True):
    with tempfile.TemporaryDirectory(prefix='pr78-server-smoke-') as work:
        with socket.socket() as listener:
            listener.bind(('127.0.0.1',0)); port=listener.getsockname()[1]
        pathlib.Path(work,'config.properties').write_text(f'server.port={port}\nserver.tls.enabled={str(tls).lower()}\n',encoding='utf-8')
        logfile=root/('server-tls.log' if tls else 'server-tcp.log')
        with logfile.open('w',encoding='utf-8') as out:
            p=subprocess.Popen([java,'-cp',cp,'com.group14.server.ServerMain'],cwd=work,stdout=out,stderr=subprocess.STDOUT,creationflags=subprocess.CREATE_NO_WINDOW)
            try:
                for attempt in range(100):
                    if p.poll() is not None: raise AssertionError('server exited before listen')
                    if '[INFO]' in logfile.read_text(encoding='utf-8'): break
                    time.sleep(.1)
                else: raise AssertionError('server did not listen within 10s')
                with socket.create_connection(('127.0.0.1',port),timeout=2) as sock:
                    sock.settimeout(2)
                    print(f'PASS TCP connect to actual ServerMain tls={tls} port={port}',flush=True)
                    if tls:
                        ctx=ssl.SSLContext(ssl.PROTOCOL_TLS_CLIENT);ctx.check_hostname=False;ctx.verify_mode=ssl.CERT_NONE
                        try:
                            with ctx.wrap_socket(sock,server_hostname='localhost') as secure: secure.do_handshake()
                            raise AssertionError('Unexpected handshake success; inspect changed server')
                        except (TimeoutError, socket.timeout):
                            print('LIMITATION actual ServerMain TLS handshake timed out at 2s; accept loop has no handler/read/handshake',flush=True)
                    else:
                        sock.sendall(json.dumps({'action':'login','username':'probe-only','password':'not-a-real-account'}).encode()+b'\n')
                        try:
                            received=sock.recv(1024)
                            raise AssertionError('Unexpected server response/close: '+repr(received))
                        except socket.timeout:
                            print('LIMITATION actual ServerMain accepted TCP but returned no response within 2s; auth/chat backend absent',flush=True)
            finally:
                p.terminate()
                try: p.wait(timeout=5)
                except subprocess.TimeoutExpired: p.kill();p.wait(timeout=5)
                print(f'CLEANUP test server stopped tls={tls} pid={p.pid}',flush=True)
print('DONE bounded actual-server smoke checks; no backend success claim',flush=True)