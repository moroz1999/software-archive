import {useTranslation} from 'react-i18next';
import type {ReleaseLaunch} from '@/entities/software';
import {Button} from '@/shared/ui/button';
import {ItemRow} from '@/shared/ui/item-row';
import {Stack} from '@/shared/ui/stack';
import {Text} from '@/shared/ui/typography';

export interface LaunchFileChoiceProps {
    readonly files: ReleaseLaunch['files'];
    readonly onChoose: (file: ReleaseLaunch['files'][number]) => void;
}

/** The files that start the release, in its order, each with its own button to start it. */
export function LaunchFileChoice({files, onChoose}: LaunchFileChoiceProps) {
    const {t} = useTranslation();
    return (
        <Stack gap="md">
            <Text>{t('release.chooseFile')}</Text>
            <Stack as="ul" gap="sm" ariaLabel={t('release.launchFiles')}>
                {files.map((file) => (
                    <Stack as="li" key={file.id}>
                        <ItemRow
                            trailing={(
                                <Button
                                    ariaLabel={t('release.playNamed', {title: file.name})}
                                    onClick={() => {
                                        onChoose(file);
                                    }}
                                >
                                    {t('release.play')}
                                </Button>
                            )}
                        >
                            <Text>{file.name}</Text>
                        </ItemRow>
                    </Stack>
                ))}
            </Stack>
        </Stack>
    );
}
