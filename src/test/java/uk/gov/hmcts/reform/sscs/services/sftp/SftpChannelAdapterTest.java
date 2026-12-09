package uk.gov.hmcts.reform.sscs.services.sftp;

import static com.google.common.collect.Lists.newArrayList;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.jcraft.jsch.ChannelSftp;
import com.jcraft.jsch.JSch;
import com.jcraft.jsch.JSchException;
import com.jcraft.jsch.Session;
import com.jcraft.jsch.SftpATTRS;
import com.jcraft.jsch.SftpException;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.util.List;
import java.util.Vector;
import org.apache.commons.io.IOUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.gov.hmcts.reform.sscs.config.properties.SftpSshProperties;
import uk.gov.hmcts.reform.sscs.exceptions.SftpCustomException;
import uk.gov.hmcts.reform.sscs.services.gaps2.files.Gaps2File;

@ExtendWith(MockitoExtension.class)
class SftpChannelAdapterTest {

    @Mock
    private JSch jsch;

    @Mock
    private Session session;

    @Mock
    private ChannelSftp channel;

    @Mock
    private SftpATTRS sftpattrs;

    @Mock
    private ChannelSftp.LsEntry entry;

    private final SftpSshProperties props = new SftpSshProperties();

    private static final String rname1 = "SSCS_Extract_Reference_2000-01-01-01-01-01.xml";
    private static final String rname2 = "SSCS_Extract_Reference_2000-01-01-01-01-02.xml";
    private static final String rname3 = "SSCS_Extract_Reference_2000-01-01-01-01-03.xml";
    private static final String dname1 = "SSCS_Extract_Delta_2000-01-01-01-01-01.xml";
    private static final String dname2 = "SSCS_Extract_Delta_2000-01-01-01-01-02.xml";
    private static final String dname3 = "SSCS_Extract_Delta_2000-01-01-01-01-03.xml";
    private SftpChannelAdapter sftp;

    @BeforeEach
    void setUp() throws Exception {
        props.setHost("host");
        props.setInputDirectory("in");
        props.setKeyLocation("key");
        props.setPort(123);
        props.setUsername("user");

        lenient().when(jsch.getSession(
            "user",
            "host",
            123)).thenReturn(session);
        lenient().when(session.openChannel("sftp")).thenReturn(channel);
        lenient().when(channel.get("xxx")).thenReturn(new ByteArrayInputStream("abc".getBytes()));

        lenient().when(entry.getAttrs()).thenReturn(sftpattrs);

        sftp = new SftpChannelAdapter(jsch, props);
    }

    private void verifyConnection() throws JSchException, SftpException {
        verify(jsch).addIdentity("SSCS-SFTP", "key".getBytes(), null, null);
        verify(jsch).getSession("user", "host", 123);
        verify(session).setConfig("StrictHostKeyChecking", "no");
        verify(session).connect(60000);
        verify(session).openChannel("sftp");
        verify(channel).connect();
        verify(channel).cd("in");

    }

    @Test
    void shouldCheckDirectoriesGivenInitialising() throws Exception {
        sftp.init();
        verify(channel).stat("processed/");
        verify(channel).stat("failed/");

        verifyConnection();
    }

    @Test
    void shouldCreateDirectoriesGivenNoneSet() throws Exception {
        doThrow(new SftpException(1, "")).when(channel).stat("processed/");
        doThrow(new SftpException(1, "")).when(channel).stat("failed/");

        sftp.init();

        verify(channel).stat("processed/");
        verify(channel).stat("failed/");
        verify(channel).mkdir("processed/");
        verify(channel).mkdir("failed/");

        verifyConnection();
    }

    @Test
    void shouldNotCreateDirectoriesGivenNoneSetAndThrowException() throws SftpException {
        doThrow(SftpException.class).when(channel).stat(anyString());
        doThrow(SftpException.class).when(channel).mkdir(anyString());

        assertThatThrownBy(() -> sftp.init()).isInstanceOf(SftpCustomException.class);
    }

    @Test
    void shouldThrowExceptionOnInitializeJch() throws JSchException {
        doThrow(JSchException.class).when(jsch).addIdentity(any(), any(), any(), any());

        assertThatThrownBy(() -> sftp.init()).isInstanceOf(SftpCustomException.class);
    }

    @Test
    void shouldThrowExceptionOnSessionConnect() throws JSchException {
        doThrow(JSchException.class).when(session).connect(anyInt());

        assertThatThrownBy(() -> sftp.init()).isInstanceOf(SftpCustomException.class);
    }

    @Test
    void shouldThrowExceptionOnChannelConnect() throws JSchException {
        doThrow(JSchException.class).when(channel).connect();

        assertThatThrownBy(() -> sftp.init()).isInstanceOf(SftpCustomException.class);
    }

    @Test
    void shouldThrowExceptionOnChannelCd() throws SftpException {
        doThrow(SftpException.class).when(channel).cd(anyString());

        assertThatThrownBy(() -> sftp.init()).isInstanceOf(SftpCustomException.class);
    }

    @SuppressWarnings("unchecked")
    @Test
    void shouldReturnListOfFilesGivenPath() throws Exception {
        List<ChannelSftp.LsEntry> lsEntries = newArrayList(entry, entry, entry, entry, entry, entry);

        when(entry.getFilename())
            .thenReturn(rname2)
            .thenReturn(dname1)
            .thenReturn(dname2)
            .thenReturn(dname3)
            .thenReturn(rname1)
            .thenReturn(rname3);

        when(channel.ls("*.xml")).thenReturn(new Vector(lsEntries)); //NOPMD

        List<Gaps2File> list = sftp.listIncoming();
        assertThat(list).hasSize(6);
        assertThat(list.get(0).getName()).isEqualTo(rname1);
        assertThat(list.get(1).getName()).isEqualTo(dname1);
        assertThat(list.get(2).getName()).isEqualTo(rname2);
        assertThat(list.get(3).getName()).isEqualTo(dname2);
        assertThat(list.get(4).getName()).isEqualTo(rname3);
        assertThat(list.get(5).getName()).isEqualTo(dname3);

        verify(channel).ls("*.xml");

        verifyConnection();
    }

    @SuppressWarnings("unchecked")
    @Test
    void shouldReturnFilesGivenProcessedFilesExists() throws Exception {
        List<ChannelSftp.LsEntry> lsEntries = newArrayList(entry, entry);

        when(entry.getFilename()).thenReturn(dname1).thenReturn(dname2);
        when(channel.ls("processed/*.xml")).thenReturn(new Vector(lsEntries)); //NOPMD

        List<Gaps2File> list = sftp.listProcessed();
        assertThat(list).hasSize(2);
        assertThat(list.get(0).getName()).isEqualTo(dname1);
        assertThat(list.get(1).getName()).isEqualTo(dname2);

        verify(channel).ls("processed/*.xml");

        verifyConnection();
    }

    @SuppressWarnings("unchecked")
    @Test
    void shouldReturnFileGivenFailedFileExists() throws Exception {
        List<ChannelSftp.LsEntry> lsEntries = newArrayList(entry);

        when(entry.getFilename()).thenReturn(dname1);
        when(channel.ls("failed/*.xml")).thenReturn(new Vector(lsEntries)); //NOPMD

        List<Gaps2File> list = sftp.listFailed();
        assertThat(list).hasSize(1);
        assertThat(list.get(0).getName()).isEqualTo(dname1);

        verify(channel).ls("failed/*.xml");

        verifyConnection();
    }

    @Test
    void shouldThrowSftpExceptionOnListFiles() throws Exception {

        doThrow(SftpException.class).when(channel).ls("failed/*.xml");

        assertThatThrownBy(() -> sftp.listFailed()).isInstanceOf(SftpCustomException.class);
    }

    @Test
    void shouldThrowExceptionIfThrowExceptionOnListFiles() throws Exception {

        doThrow(NullPointerException.class).when(channel).ls("failed/*.xml");

        assertThatThrownBy(() -> sftp.listFailed()).isInstanceOf(Exception.class);
        verify(channel).ls("failed/*.xml");

        verifyConnection();
    }

    @Test
    @SuppressWarnings("unchecked") // API is unchecked
    void shouldThrowExceptionIfProcessedFolderIsEmpty() throws Exception {
        List<ChannelSftp.LsEntry> lsEntries = newArrayList();
        when(channel.ls("processed/*.xml")).thenReturn(new Vector(lsEntries));

        assertThatThrownBy(() -> sftp.listProcessed()).isInstanceOf(Exception.class);
        verify(channel).ls("processed/*.xml");

        verifyConnection();
    }

    @Test
    void shouldReturnInputStreamGivenAFileName() throws Exception {
        InputStream is = sftp.getInputStream("xxx");
        assertThat(IOUtils.toString(is, Charset.defaultCharset())).isEqualTo("abc");

        verify(channel).get("xxx");

        verifyConnection();
    }

    @Test
    void shouldThrowExceptionGettingIsGivenGetFails() throws SftpException {
        doThrow(SftpException.class).when(channel).get(anyString());
        assertThatThrownBy(() -> sftp.getInputStream("xxx")).isInstanceOf(SftpCustomException.class);
    }

    @Test
    void shouldMoveAFileGivenTheDestination() throws SftpException, JSchException {
        sftp.move(true, "xxx");
        verify(channel).connect();
        verify(channel).put(SftpChannelAdapter.DUMMY, "processed/xxx");
        verifyConnection();
    }

    @Test
    void shouldThrowExceptionGivenMoveFails() throws Exception {
        doThrow(SftpException.class).when(channel).put(any(InputStream.class), any());
        assertThatThrownBy(() -> sftp.move(true, "xxx")).isInstanceOf(SftpCustomException.class);
    }

    @Test
    void shouldCloseAllSessions() throws Exception {
        sftp.init();
        sftp.openConnectedChannel(2);

        sftp.close();

        verify(session).disconnect();
        verify(channel).disconnect();

    }

    @Test
    void shouldReusableOpenConnectedChannel() throws Exception {
        sftp.init();

        sftp.openConnectedChannel(2);

        verify(jsch).addIdentity("SSCS-SFTP", "key".getBytes(), null, null);
        verify(jsch).getSession("user", "host", 123);
        verify(session).setConfig("StrictHostKeyChecking", "no");
        verify(session).connect(60000);
        verify(session, times(2)).openChannel("sftp");
        verify(channel, times(2)).connect();
        verify(channel).cd("in");
    }

}
